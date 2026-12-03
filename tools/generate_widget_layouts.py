#!/usr/bin/env python3
"""
Generates the digital face's widget layouts, one per DigitalStyle:

    app/src/main/res/layout/widget_digital_<style>.xml

A widget cannot change a view's font, so each style is its own layout (and switching
style inflates fresh). Everything else is identical, so it comes from one template here.
The style ids and fonts must match DigitalStyle in data/model/ClockConfig.kt, and the
label fonts LabelFont there and LabelFont.faceLabelView in widget/ClockFaceResources.kt.

Run from the repo root:  python3 tools/generate_widget_layouts.py
"""

from pathlib import Path

OUT = Path(__file__).resolve().parent.parent / "app" / "src" / "main" / "res" / "layout"

# id: (time font, stacked)
STYLES = {
    "clean": ("sans-serif", False),
    "thin": ("sans-serif-thin", False),
    "bold": ("sans-serif-black", False),
    "condensed": ("sans-serif-condensed", False),
    "serif": ("serif", False),
    "mono": ("monospace", False),
    "stacked": ("sans-serif-black", True),
    # Seven-segment fonts from tools/generate_segment_fonts.py.
    "lcd": ("@font/segment_lcd", False),
    "led": ("@font/segment_led", False),
}

LABEL_FONTS = {
    "sans": "sans-serif-medium",
    "serif": "serif",
    "condensed": "sans-serif-condensed",
    "smallcaps": "sans-serif-smallcaps",
    "mono": "monospace",
    "script": "cursive",
    "casual": "casual",
}


def face_labels() -> str:
    out = ""
    for name, family in LABEL_FONTS.items():
        out += f'''            <TextView
                android:id="@+id/face_label_{name}"
                android:layout_width="wrap_content"
                android:layout_height="wrap_content"
                android:ellipsize="end"
                android:fontFamily="{family}"
                android:gravity="center"
                android:includeFontPadding="false"
                android:maxLines="1"
                android:textColor="@color/clock_preview_marks"
                android:textSize="12sp"
                android:visibility="gone" />
'''
    return out


def time_view(family: str, stacked: bool) -> str:
    if stacked:
        extra = '''                        android:gravity="center"
                        android:lineSpacingMultiplier="0.82"
                        android:maxLines="2"
                        android:format12Hour="hh&#10;mm"
                        android:format24Hour="HH&#10;mm"
'''
    else:
        extra = '''                        android:maxLines="1"
                        android:format12Hour="h:mm"
                        android:format24Hour="HH:mm"
'''
    return f'''                <!--
                    The time over its unlit segments (digital_ghost, "88:88"), shown only by
                    the segment styles. The time is end-aligned so a 12-hour "9:41" leaves
                    the first digit dark. Tabular figures keep the width steady.
                -->
                <FrameLayout
                    android:layout_width="wrap_content"
                    android:layout_height="wrap_content">

                    <TextView
                        android:id="@+id/digital_ghost"
                        android:layout_width="wrap_content"
                        android:layout_height="wrap_content"
                        android:fontFamily="{family}"
                        android:fontFeatureSettings="tnum"
                        android:importantForAccessibility="no"
                        android:includeFontPadding="false"
                        android:maxLines="1"
                        android:text="88:88"
                        android:textColor="@color/clock_preview_hands"
                        android:textSize="40sp"
                        android:visibility="gone" />

                    <TextClock
                        android:id="@+id/digital_time"
                        android:layout_width="wrap_content"
                        android:layout_height="wrap_content"
                        android:layout_gravity="end"
                        android:fontFamily="{family}"
                        android:fontFeatureSettings="tnum"
                        android:includeFontPadding="false"
{extra}                        android:textColor="@color/clock_preview_hands"
                        android:textSize="40sp" />
                </FrameLayout>
'''


def side_text(view: str, vid: str, extra: str) -> str:
    return f'''                    <{view}
                        android:id="@+id/{vid}"
                        android:layout_width="wrap_content"
                        android:layout_height="wrap_content"
                        android:fontFamily="sans-serif-medium"
                        android:includeFontPadding="false"
                        android:maxLines="1"
                        android:textAllCaps="true"
                        android:textColor="@color/clock_preview_marks"
                        android:textSize="12sp"
{extra}                        android:visibility="gone" />
'''


def side_left() -> str:
    """Weekday over AM/PM, left of the time, as on a wall clock (DigitalArrangement.SIDES)."""
    return f'''                <!-- Beside the time (DigitalArrangement.SIDES): weekday over AM/PM. -->
                <LinearLayout
                    android:id="@+id/side_left"
                    android:layout_width="wrap_content"
                    android:layout_height="wrap_content"
                    android:gravity="start|center_vertical"
                    android:orientation="vertical"
                    android:visibility="gone">

{side_text("TextClock", "side_weekday", '''                        android:format12Hour="EEE"
                        android:format24Hour="EEE"
''')}
{side_text("TextClock", "side_ampm", '''                        android:format12Hour="a"
                        android:format24Hour="a"
''')}                </LinearLayout>
'''


def side_right() -> str:
    """Day/night indicator over the date, right of the time."""
    return f'''                <!-- Beside the time: day/night icon or time difference, over the date. -->
                <LinearLayout
                    android:id="@+id/side_right"
                    android:layout_width="wrap_content"
                    android:layout_height="wrap_content"
                    android:gravity="start|center_vertical"
                    android:orientation="vertical"
                    android:visibility="gone">

                    <ImageView
                        android:id="@+id/side_indicator"
                        android:layout_width="14dp"
                        android:layout_height="14dp"
                        android:background="@drawable/indicator_disc"
                        android:importantForAccessibility="no"
                        android:padding="2dp"
                        android:scaleType="fitCenter"
                        android:src="@drawable/indicator_sun"
                        android:visibility="gone" />

{side_text("TextView", "side_offset", "")}
{side_text("TextClock", "side_date", '''                        android:format12Hour="d MMM"
                        android:format24Hour="d MMM"
''')}                </LinearLayout>
'''


def layout(style: str, family: str, stacked: bool) -> str:
    return f'''<?xml version="1.0" encoding="utf-8"?>
<!-- Generated by tools/generate_widget_layouts.py. Edit the script, not this file. -->
<!--
    Digital face, "{style}" style. The ids shared with widget_clock (widget_root, clock_bg,
    label_row, label, label_separator, weekday, face_label_*) are set by the same code in
    ClockRemoteViews. digital_box and clock_bg are sized to the panel per widget size
    (DigitalLayout in DigitalClock.kt), and digital_box centres one column: the label on the face (when chosen), the time, and the date line,
    so the group stays centred whatever is shown. On a wide, short widget the weekday,
    AM/PM, indicator and date go in side_left and side_right beside the time instead. Text sizes come from DigitalClock.kt.
-->
<LinearLayout xmlns:android="http://schemas.android.com/apk/res/android"
    android:id="@+id/widget_root"
    android:layout_width="match_parent"
    android:layout_height="match_parent"
    android:gravity="center"
    android:orientation="vertical"
    android:padding="6dp">

    <FrameLayout
        android:layout_width="match_parent"
        android:layout_height="0dp"
        android:layout_weight="1">

        <!-- The panel behind the time: sized and rounded at runtime (ClockRemoteViews). -->
        <ImageView
            android:id="@+id/clock_bg"
            android:layout_width="160dp"
            android:layout_height="80dp"
            android:layout_gravity="center"
            android:clipToOutline="true"
            android:importantForAccessibility="no"
            android:scaleType="fitXY"
            android:src="@drawable/digital_panel"
            android:tint="@color/clock_preview_face" />

        <LinearLayout
            android:id="@+id/digital_box"
            android:layout_width="160dp"
            android:layout_height="80dp"
            android:layout_gravity="center"
            android:gravity="center"
            android:importantForAccessibility="no"
            android:orientation="vertical">

{face_labels()}
            <LinearLayout
                android:layout_width="wrap_content"
                android:layout_height="wrap_content"
                android:gravity="center"
                android:orientation="horizontal">

{side_left()}
{time_view(family, stacked)}
                <TextClock
                    android:id="@+id/digital_ampm"
                    android:layout_width="wrap_content"
                    android:layout_height="wrap_content"
                    android:layout_marginStart="3dp"
                    android:fontFamily="sans-serif-medium"
                    android:format12Hour="a"
                    android:format24Hour=""
                    android:includeFontPadding="false"
                    android:maxLines="1"
                    android:textColor="@color/clock_preview_marks"
                    android:textSize="12sp" />

{side_right()}
            </LinearLayout>

            <!-- Date line: day/night icon or time difference, weekday, date. -->
            <LinearLayout
                android:id="@+id/digital_date_row"
                android:layout_width="wrap_content"
                android:layout_height="wrap_content"
                android:layout_marginTop="2dp"
                android:gravity="center_vertical"
                android:orientation="horizontal">

                <ImageView
                    android:id="@+id/digital_indicator"
                    android:layout_width="12dp"
                    android:layout_height="12dp"
                    android:layout_marginEnd="4dp"
                    android:background="@drawable/indicator_disc"
                    android:importantForAccessibility="no"
                    android:padding="2dp"
                    android:scaleType="fitCenter"
                    android:src="@drawable/indicator_sun"
                    android:visibility="gone" />

                <TextView
                    android:id="@+id/digital_offset"
                    android:layout_width="wrap_content"
                    android:layout_height="wrap_content"
                    android:layout_marginEnd="6dp"
                    android:fontFamily="sans-serif-medium"
                    android:includeFontPadding="false"
                    android:maxLines="1"
                    android:textColor="@color/clock_preview_marks"
                    android:textSize="12sp"
                    android:visibility="gone" />

                <TextClock
                    android:id="@+id/digital_weekday"
                    android:layout_width="wrap_content"
                    android:layout_height="wrap_content"
                    android:layout_marginEnd="4dp"
                    android:fontFamily="sans-serif-medium"
                    android:format12Hour="EEE"
                    android:format24Hour="EEE"
                    android:includeFontPadding="false"
                    android:maxLines="1"
                    android:textColor="@color/clock_preview_marks"
                    android:textSize="12sp"
                    android:visibility="gone" />

                <TextClock
                    android:id="@+id/digital_date"
                    android:layout_width="wrap_content"
                    android:layout_height="wrap_content"
                    android:fontFamily="sans-serif-medium"
                    android:format12Hour="d MMM"
                    android:format24Hour="d MMM"
                    android:includeFontPadding="false"
                    android:maxLines="1"
                    android:textColor="@color/clock_preview_marks"
                    android:textSize="12sp" />
            </LinearLayout>
        </LinearLayout>
    </FrameLayout>

    <LinearLayout
        android:id="@+id/label_row"
        android:layout_width="wrap_content"
        android:layout_height="wrap_content"
        android:layout_marginTop="4dp"
        android:background="@drawable/widget_label_pill"
        android:backgroundTint="@color/clock_preview_face"
        android:gravity="center_vertical"
        android:importantForAccessibility="no"
        android:orientation="horizontal"
        android:paddingStart="10dp"
        android:paddingTop="2dp"
        android:paddingEnd="10dp"
        android:paddingBottom="2dp">

        <TextView
            android:id="@+id/label"
            android:layout_width="wrap_content"
            android:layout_height="wrap_content"
            android:ellipsize="end"
            android:fontFamily="sans-serif-medium"
            android:maxLines="1"
            android:maxWidth="160dp"
            android:text="@string/widget_placeholder_label"
            android:textColor="@color/clock_preview_marks"
            android:textSize="13sp" />

        <TextView
            android:id="@+id/label_separator"
            android:layout_width="wrap_content"
            android:layout_height="wrap_content"
            android:text="@string/widget_label_separator"
            android:textColor="@color/clock_preview_marks"
            android:textSize="13sp" />

        <TextClock
            android:id="@+id/weekday"
            android:layout_width="wrap_content"
            android:layout_height="wrap_content"
            android:format12Hour="EEE"
            android:format24Hour="EEE"
            android:textColor="@color/clock_preview_marks"
            android:textSize="13sp" />
    </LinearLayout>
</LinearLayout>
'''


def main():
    for style, (family, stacked) in STYLES.items():
        (OUT / f"widget_digital_{style}.xml").write_text(layout(style, family, stacked))
    print(f"Wrote {len(STYLES)} layouts to {OUT}")


if __name__ == "__main__":
    main()
