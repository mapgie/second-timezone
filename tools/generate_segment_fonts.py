#!/usr/bin/env python3
"""
Generates the seven-segment digits for the LCD and LED faces, twice from one set of
outlines:

    app/src/main/res/font/segment_lcd.ttf, segment_led.ttf
        Fonts, for the in-app previews.
    app/src/main/res/drawable/segment_lcd_0.xml ... segment_lcd_9.xml, segment_lcd_colon.xml
    (and the same for led)
        One white vector per digit, for the widget.

A widget can't use an app's fonts: the launcher inflates its views in a restricted
context and TextView then ignores font resources. So on the home screen each digit is a
picture, swapped by the app once a minute (MinuteRedraw). Each digit is the same seven
segments, lit or not. Each picture is one digit's advance wide and the font's line box
tall, so a row of them lines up exactly as the font would set the time.

The advances are fixed so DigitalStyle in data/model/ClockConfig.kt can size the time
exactly: its digitEm and colonEm are a style's advance and colon_advance over
UNITS_PER_EM, and the widget sizes each picture from them. Change them together.

Needs fontTools (pip install fonttools). Run from the repo root:
    python3 tools/generate_segment_fonts.py
"""

import math
from dataclasses import dataclass
from pathlib import Path

from fontTools.fontBuilder import FontBuilder
from fontTools.pens.ttGlyphPen import TTGlyphPen

RES = Path(__file__).resolve().parent.parent / "app" / "src" / "main" / "res"
OUT = RES / "font"
DRAWABLES = RES / "drawable"

UNITS_PER_EM = 1000
HEIGHT = 700          # digit ink from the baseline to the top
ASCENT = 760          # line box: the digits sit centred in it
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


@dataclass(frozen=True)
class Spec:
    thickness: int        # segment stroke
    gap: int              # clear space between neighbouring segments
    width: int            # digit ink, outer edge to outer edge, before the slant
    advance: int          # digit advance, the same for every digit
    colon_advance: int
    slant: float = 0.0    # degrees, leaning right
    round_dots: bool = False


# Digits about 0.57 as wide as they are tall, strokes about an eighth of the height and
# narrow seams, like a real display. A "1" lights the right-hand segments of a full cell,
# as on the real thing; the unlit segments drawn behind the time keep that from reading
# as a gap.
STYLES = {
    # Calculator LCD: slimmer strokes, leaning, square colon.
    "segment_lcd": Spec(thickness=84, gap=7, width=390, advance=520, colon_advance=200, slant=6.0),
    # Bedside LED: heavier strokes, upright, round colon dots.
    "segment_led": Spec(thickness=104, gap=9, width=410, advance=520, colon_advance=200, round_dots=True),
}


def segments(s: Spec):
    """The seven segments as polygons. Each is a bar along its centre line with 45-degree
    ends, so neighbours meet in a thin diagonal seam [gap] wide and the outer corners
    are bevelled, as on an LED or LCD."""
    h = s.thickness / 2
    left = (s.advance - s.width) / 2 + h
    right = (s.advance + s.width) / 2 - h
    top, mid, bottom = HEIGHT - h, HEIGHT / 2, h
    # Pull each tip back so the seam between two tips is [gap] wide, measured square on.
    g = s.gap / math.sqrt(2)

    def horizontal(y, x0, x1):
        return [(x0 + g, y), (x0 + g + h, y + h), (x1 - g - h, y + h),
                (x1 - g, y), (x1 - g - h, y - h), (x0 + g + h, y - h)]

    def vertical(x, y0, y1):
        return [(x, y0 + g), (x - h, y0 + g + h), (x - h, y1 - g - h),
                (x, y1 - g), (x + h, y1 - g - h), (x + h, y0 + g + h)]

    return {
        "a": horizontal(top, left, right),
        "g": horizontal(mid, left, right),
        "d": horizontal(bottom, left, right),
        "f": vertical(left, mid, top),
        "b": vertical(right, mid, top),
        "e": vertical(left, bottom, mid),
        "c": vertical(right, bottom, mid),
    }


def colon_dots(s: Spec):
    cx = s.colon_advance / 2
    r = s.thickness * 0.55
    dots = []
    for cy in (HEIGHT * 0.30, HEIGHT * 0.70):
        if s.round_dots:
            n = 24
            dots.append([(cx + r * math.cos(2 * math.pi * i / n), cy + r * math.sin(2 * math.pi * i / n))
                         for i in range(n)])
        else:
            dots.append([(cx - r, cy - r), (cx - r, cy + r), (cx + r, cy + r), (cx + r, cy - r)])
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


def build(name: str, s: Spec, path: Path) -> Path:
    segs = segments(s)
    glyphs = {".notdef": glyph([]), "space": glyph([])}
    advances = {".notdef": s.advance, "space": s.advance}
    cmap = {ord(" "): "space"}
    for d, lit in DIGITS.items():
        g = f"digit{d}"
        glyphs[g] = glyph([slanted(segs[x], s.slant) for x in lit])
        advances[g] = s.advance
        cmap[ord(d)] = g
    glyphs["colon"] = glyph([slanted(c, s.slant) for c in colon_dots(s)])
    advances["colon"] = s.colon_advance
    cmap[ord(":")] = "colon"

    order = list(glyphs)
    fb = FontBuilder(UNITS_PER_EM, isTTF=True)
    fb.setupGlyphOrder(order)
    fb.setupCharacterMap(cmap)
    fb.setupGlyf(glyphs)
    glyf = fb.font["glyf"]
    metrics = {}
    for g in order:
        glyf[g].recalcBounds(glyf)
        metrics[g] = (advances[g], getattr(glyf[g], "xMin", 0))
    fb.setupHorizontalMetrics(metrics)
    fb.setupHorizontalHeader(ascent=ASCENT, descent=DESCENT)
    family = "Second Timezone " + name.split("_")[-1].upper()
    fb.setupNameTable({"familyName": family, "styleName": "Regular"})
    fb.setupOS2(
        sTypoAscender=ASCENT, sTypoDescender=DESCENT, sTypoLineGap=0,
        usWinAscent=ASCENT, usWinDescent=-DESCENT, fsType=0,
    )
    fb.setupPost()
    fb.save(str(path))
    return path


def vector(contours, width: int, path: Path) -> Path:
    """A white vector drawable of [contours], [width] units wide and the line box tall,
    flipped from the font's y-up to the drawable's y-down."""
    height = ASCENT - DESCENT
    data = " ".join(
        "M" + " L".join(f"{x:.1f},{ASCENT - y:.1f}" for x, y in c) + " Z" for c in contours
    )
    path.write_text(f'''<?xml version="1.0" encoding="utf-8"?>
<!-- Generated by tools/generate_segment_fonts.py. Edit the script, not this file. -->
<vector xmlns:android="http://schemas.android.com/apk/res/android"
    android:width="{width / 10:g}dp"
    android:height="{height / 10:g}dp"
    android:viewportWidth="{width}"
    android:viewportHeight="{height}">
    <path
        android:fillColor="#FFFFFFFF"
        android:pathData="{data}" />
</vector>
''')
    return path


def build_drawables(name: str, s: Spec) -> list:
    segs = segments(s)
    written = []
    for d, lit in DIGITS.items():
        contours = [slanted(segs[x], s.slant) for x in lit]
        written.append(vector(contours, s.advance, DRAWABLES / f"{name}_{d}.xml"))
    colon = [slanted(c, s.slant) for c in colon_dots(s)]
    written.append(vector(colon, s.colon_advance, DRAWABLES / f"{name}_colon.xml"))
    return written


def main():
    OUT.mkdir(parents=True, exist_ok=True)
    for name, spec in STYLES.items():
        print("Wrote", build(name, spec, OUT / f"{name}.ttf"))
        print(f"Wrote {len(build_drawables(name, spec))} drawables for {name}")


if __name__ == "__main__":
    main()
