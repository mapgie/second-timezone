#!/usr/bin/env python3
"""
Generates the seven-segment fonts for the LCD and LED digital styles:

    app/src/main/res/font/segment_lcd.ttf   slanted, slimmer segments
    app/src/main/res/font/segment_led.ttf   upright, heavier segments

A widget's clock has to be a TextClock for the launcher to tick it, so the segments
can't be views of their own: they are drawn here as the glyphs of a font instead. Each
digit is the same seven hexagonal segments, lit or not. The fonts hold only 0-9, the
colon and a space, which is all the time patterns produce.

Metrics are fixed so DigitalStyle in data/model/ClockConfig.kt can size the time
exactly: every digit advances DIGIT_ADVANCE units and the colon COLON_ADVANCE, out of
UNITS_PER_EM (0.62 em and 0.22 em).

Needs fontTools (pip install fonttools). Run from the repo root:
    python3 tools/generate_segment_fonts.py
"""

import math
from pathlib import Path

from fontTools.fontBuilder import FontBuilder
from fontTools.pens.ttGlyphPen import TTGlyphPen

OUT = Path(__file__).resolve().parent.parent / "app" / "src" / "main" / "res" / "font"

UNITS_PER_EM = 1000
DIGIT_ADVANCE = 620
COLON_ADVANCE = 220
HEIGHT = 700          # digit ink from the baseline to the top
WIDTH = 480           # digit ink, before the slant
ASCENT = 760          # line box: digits sit centred in it
DESCENT = -60

#      a
#    f   b
#      g
#    e   c
#      d
DIGITS = {
    "0": "abcdef", "1": "bc", "2": "abged", "3": "abgcd", "4": "fgbc",
    "5": "afgcd", "6": "afgedc", "7": "abc", "8": "abcdefg", "9": "abcdfg",
}

STYLES = {
    # name: (segment thickness, gap between segments, slant in degrees)
    "segment_lcd": (78, 10, 7.0),
    "segment_led": (100, 14, 0.0),
}


def hexagon_h(x0, x1, y, t, gap):
    """A horizontal segment along y from corner x0 to corner x1, pointed at both ends."""
    h = t / 2
    return [(x0 + gap, y), (x0 + gap + h, y - h), (x1 - gap - h, y - h),
            (x1 - gap, y), (x1 - gap - h, y + h), (x0 + gap + h, y + h)]


def hexagon_v(x, y0, y1, t, gap):
    """A vertical segment along x from corner y0 up to corner y1."""
    h = t / 2
    return [(x, y0 + gap), (x - h, y0 + gap + h), (x - h, y1 - gap - h),
            (x, y1 - gap), (x + h, y1 - gap - h), (x + h, y0 + gap + h)]


def segments(t, gap):
    left = (DIGIT_ADVANCE - WIDTH) / 2 + t / 2
    right = (DIGIT_ADVANCE + WIDTH) / 2 - t / 2
    top, mid, bottom = HEIGHT - t / 2, HEIGHT / 2, t / 2
    return {
        "a": hexagon_h(left, right, top, t, gap),
        "g": hexagon_h(left, right, mid, t, gap),
        "d": hexagon_h(left, right, bottom, t, gap),
        "f": hexagon_v(left, mid, top, t, gap),
        "b": hexagon_v(right, mid, top, t, gap),
        "e": hexagon_v(left, bottom, mid, t, gap),
        "c": hexagon_v(right, bottom, mid, t, gap),
    }


def colon_dots(t):
    cx = COLON_ADVANCE / 2
    side = t * 1.05
    dots = []
    for cy in (HEIGHT * 0.28, HEIGHT * 0.72):
        dots.append([(cx - side / 2, cy - side / 2), (cx - side / 2, cy + side / 2),
                     (cx + side / 2, cy + side / 2), (cx + side / 2, cy - side / 2)])
    return dots


def slanted(points, slant):
    """Leans a contour right, pivoting on the middle line so the ink stays in its advance."""
    k = math.tan(math.radians(slant))
    return [(x + (y - HEIGHT / 2) * k, y) for x, y in points]


def clockwise(points):
    """TrueType wants outer contours clockwise (negative signed area in y-up space)."""
    area = sum(x0 * y1 - x1 * y0 for (x0, y0), (x1, y1) in zip(points, points[1:] + points[:1]))
    return points if area < 0 else points[::-1]


def glyph(contours):
    pen = TTGlyphPen(None)
    for c in contours:
        c = clockwise([(round(x), round(y)) for x, y in c])
        pen.moveTo(c[0])
        for p in c[1:]:
            pen.lineTo(p)
        pen.closePath()
    return pen.glyph()


def build(name, t, gap, slant):
    segs = segments(t, gap)
    glyphs = {".notdef": glyph([]), "space": glyph([])}
    advances = {".notdef": DIGIT_ADVANCE, "space": DIGIT_ADVANCE}
    cmap = {ord(" "): "space"}
    for d, lit in DIGITS.items():
        g = f"digit{d}"
        glyphs[g] = glyph([slanted(segs[s], slant) for s in lit])
        advances[g] = DIGIT_ADVANCE
        cmap[ord(d)] = g
    glyphs["colon"] = glyph([slanted(c, slant) for c in colon_dots(t)])
    advances["colon"] = COLON_ADVANCE
    cmap[ord(":")] = "colon"

    order = list(glyphs)
    fb = FontBuilder(UNITS_PER_EM, isTTF=True)
    fb.setupGlyphOrder(order)
    fb.setupCharacterMap(cmap)
    fb.setupGlyf(glyphs)
    metrics = {}
    for g in order:
        xmin = getattr(glyphs[g], "xMin", 0) or 0
        metrics[g] = (advances[g], xmin)
    fb.setupHorizontalMetrics(metrics)
    fb.setupHorizontalHeader(ascent=ASCENT, descent=DESCENT)
    family = "Second Timezone " + name.split("_")[1].upper()
    fb.setupNameTable({"familyName": family, "styleName": "Regular"})
    fb.setupOS2(
        sTypoAscender=ASCENT, sTypoDescender=DESCENT, sTypoLineGap=0,
        usWinAscent=ASCENT, usWinDescent=-DESCENT, fsType=0,
    )
    fb.setupPost()
    fb.font["head"].fontRevision = 1.0
    path = OUT / f"{name}.ttf"
    fb.save(str(path))
    return path


def main():
    OUT.mkdir(parents=True, exist_ok=True)
    for name, (t, gap, slant) in STYLES.items():
        print("Wrote", build(name, t, gap, slant).relative_to(OUT.parent.parent.parent.parent.parent))


if __name__ == "__main__":
    main()
