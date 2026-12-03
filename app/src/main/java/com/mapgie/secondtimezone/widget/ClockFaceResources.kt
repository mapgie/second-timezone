package com.mapgie.secondtimezone.widget

import androidx.annotation.DrawableRes
import androidx.annotation.IdRes
import com.mapgie.secondtimezone.R
import com.mapgie.secondtimezone.data.model.ClockFace
import com.mapgie.secondtimezone.data.model.DialShape
import com.mapgie.secondtimezone.data.model.LabelFont

/** The generated drawables (tools/generate_clock_faces.py) for one face. */
data class FaceDrawables(
    @DrawableRes val dial: Int,
    @DrawableRes val hour: Int,
    @DrawableRes val minute: Int,
    @DrawableRes val second: Int,
)

/** Null for the digital face, which has no dial or hands. */
val ClockFace.drawables: FaceDrawables?
    get() = when (this) {
        ClockFace.MINIMAL -> FaceDrawables(
            R.drawable.clock_dial_minimal, R.drawable.clock_hour_minimal,
            R.drawable.clock_minute_minimal, R.drawable.clock_second_minimal,
        )
        ClockFace.CLASSIC -> FaceDrawables(
            R.drawable.clock_dial_classic, R.drawable.clock_hour_classic,
            R.drawable.clock_minute_classic, R.drawable.clock_second_classic,
        )
        ClockFace.BOLD -> FaceDrawables(
            R.drawable.clock_dial_bold, R.drawable.clock_hour_bold,
            R.drawable.clock_minute_bold, R.drawable.clock_second_bold,
        )
        ClockFace.NUMERALS -> FaceDrawables(
            R.drawable.clock_dial_numerals, R.drawable.clock_hour_numerals,
            R.drawable.clock_minute_numerals, R.drawable.clock_second_numerals,
        )
        ClockFace.CHRONOGRAPH -> FaceDrawables(
            R.drawable.clock_dial_chronograph, R.drawable.clock_hour_chronograph,
            R.drawable.clock_minute_chronograph, R.drawable.clock_second_chronograph,
        )
        ClockFace.DAY_DATE -> FaceDrawables(
            R.drawable.clock_dial_daydate, R.drawable.clock_hour_daydate,
            R.drawable.clock_minute_daydate, R.drawable.clock_second_daydate,
        )
        ClockFace.DIGITAL -> null
    }

/** The layout view that writes the on-face label in this font (see widget_clock.xml). */
@get:IdRes
val LabelFont.faceLabelView: Int
    get() = when (this) {
        LabelFont.SANS -> R.id.face_label_sans
        LabelFont.SERIF -> R.id.face_label_serif
        LabelFont.CONDENSED -> R.id.face_label_condensed
        LabelFont.SMALL_CAPS -> R.id.face_label_smallcaps
        LabelFont.MONO -> R.id.face_label_mono
        LabelFont.SCRIPT -> R.id.face_label_script
        LabelFont.CASUAL -> R.id.face_label_casual
    }

/** Background drawable for a shape, or null when the dial has none. */
@get:DrawableRes
val DialShape.background: Int?
    get() = when (this) {
        DialShape.CIRCLE -> R.drawable.clock_bg_circle
        DialShape.ROUNDED -> R.drawable.clock_bg_rounded
        DialShape.NONE -> null
    }
