package com.mapgie.secondtimezone.data.model

/**
 * Everything one clock widget shows. Each placed widget has its own, keyed by its
 * appWidgetId in [com.mapgie.secondtimezone.widget.ClockWidgetStore].
 *
 * Colours are ARGB ints. Only [faceColor] carries meaningful alpha (the background
 * can be see-through); the others are drawn opaque.
 */
data class ClockConfig(
    val zoneId: String,
    /** Shown under the clock. Blank means "use the city name from [zoneId]". */
    val label: String = "",
    val showLabel: Boolean = true,
    /** Where the label goes when shown: under the clock, or written on the face. */
    val labelPlacement: LabelPlacement = LabelPlacement.BELOW,
    /** Typeface of the label written on the face. */
    val labelFont: LabelFont = LabelFont.SANS,
    val face: ClockFace = ClockFace.ANALOGUE,
    /** The analogue face's markings, hands and rim, chosen apart (see [AnalogueStyle]). */
    val marks: DialMarks = DialMarks.MINUTES,
    val hands: HandStyle = HandStyle.TAPERED,
    val rim: DialRim = DialRim.NONE,
    /** The rim's own colour; null follows the markings. Set, it stays by day and night. */
    val rimColor: Int? = null,
    val shape: DialShape = DialShape.CIRCLE,
    val faceColor: Int = ClockPalette.PAPER.face,
    val markColor: Int = ClockPalette.PAPER.marks,
    val handColor: Int = ClockPalette.PAPER.hands,
    val secondColor: Int = ClockPalette.PAPER.seconds,
    val showSeconds: Boolean = false,
    /** Digital face only: 12-hour, 24-hour, or whatever the phone uses. */
    val hourFormat: HourFormat = HourFormat.SYSTEM,
    /** The date: a window at 3 o'clock on analogue faces, a line under the digits. */
    val date: DateDisplay = DateDisplay.NONE,
    /** Whether it is day or night there: a sub-dial at 6 o'clock, or beside the date. */
    val indicator: DayNightIndicator = DayNightIndicator.NONE,
    /** The time in digits towards 6 o'clock on a face with hands, above the small dial if both. */
    val timeInDigits: TimeInDigits = TimeInDigits.NONE,
    /**
     * The mini clock's own colours ([TimeInDigits]); null follows the clock: no fill, so
     * the face shows through, and text and rim in the markings' colour. Set, they stay the
     * same by day and night.
     */
    val miniFillColor: Int? = null,
    val miniTextColor: Int? = null,
    val miniRimColor: Int? = null,
    /**
     * The Digital face's font, one of [DigitalStyle.fonts]. Kept while another face is
     * chosen, so going back to Digital brings it back. What a face draws is [digits].
     */
    val digitalStyle: DigitalStyle = DigitalStyle.CLEAN,
    /**
     * The face fades to the night colours at dusk and back at dawn (see [shownAt]). The
     * colours above are then the day's.
     */
    val fadeToNight: Boolean = false,
    /** Night background. Its opacity is not used: the day's applies at night too. */
    val nightFaceColor: Int = ClockPalette.MIDNIGHT.face,
    val nightMarkColor: Int = ClockPalette.MIDNIGHT.marks,
    val nightHandColor: Int = ClockPalette.MIDNIGHT.hands,
    val nightSecondColor: Int = ClockPalette.MIDNIGHT.seconds,
) {
    /** The text under the clock: the custom label, or the city if none was typed. */
    val displayLabel: String
        get() = label.trim().ifEmpty { cityName(zoneId) }

    /** The label row under the clock is shown (it takes height from the clock area). */
    val labelBelow: Boolean get() = showLabel && labelPlacement == LabelPlacement.BELOW

    /** The label is written across the face. */
    val labelOnFace: Boolean get() = showLabel && labelPlacement == LabelPlacement.ON_FACE

    /** An analogue face with a date window at 3 o'clock. */
    val hasDateWindow: Boolean get() = !face.isDigital && date != DateDisplay.NONE

    /** An analogue face with the small dial towards 6 o'clock: sun and moon, or the time difference. */
    val hasSubDial: Boolean get() = !face.isDigital && indicator != DayNightIndicator.NONE

    /**
     * An analogue face with the time in digits towards 6 o'clock. A digital face is digits
     * already, so it shows none, and keeps the choice for when the hands come back.
     */
    val hasTimeWindow: Boolean get() = !face.isDigital && timeInDigits != TimeInDigits.NONE

    /** The timezone the time window shows, or null for the phone's own, which follows it on a trip. */
    /** The rim's colour: its own, or the markings'. */
    val rimShown: Int get() = rimColor ?: markColor

    /** The mini clock's text: its own colour, or the markings'. */
    val miniText: Int get() = miniTextColor ?: markColor

    /** The mini clock's rim: its own colour, or the markings'. */
    val miniRim: Int get() = miniRimColor ?: markColor

    val timeWindowZoneId: String? get() = if (timeInDigits == TimeInDigits.PHONE) null else zoneId

    /** The weekday shows on the face or in the date line (red on Sundays). */
    val showsWeekday: Boolean get() = date == DateDisplay.DAY_DATE

    /**
     * The markings and rim follow the squircle background's edge rather than a circle.
     * With no background they keep to a circle.
     */
    val squircleDial: Boolean get() = shape == DialShape.ROUNDED

    /** The preset the markings, hands and rim match, or null for a look of one's own. */
    val matchingStyle: AnalogueStyle?
        get() = if (face.isDigital) null
        else AnalogueStyle.entries.firstOrNull { it.marks == marks && it.hands == hands && it.rim == rim }

    /** The analogue face with [style]'s markings, hands and rim; nothing else changes. */
    fun withStyle(style: AnalogueStyle): ClockConfig =
        copy(face = ClockFace.ANALOGUE, marks = style.marks, hands = style.hands, rim = style.rim)

    /** The digits a digital face draws: its own (Stacked, LCD, LED) or Digital's font. */
    val digits: DigitalStyle get() = face.digits ?: digitalStyle

    /**
     * The face can show seconds: the Stacked face has no room for them, and the LCD and LED
     * faces are redrawn once a minute ([redrawnEveryMinute]), too seldom for seconds.
     */
    val canShowSeconds: Boolean
        get() = !(face.isDigital && (digits.stacked || digits.segment))

    /** Seconds are shown: turned on, on a face that can show them. */
    val secondsShown: Boolean get() = showSeconds && canShowSeconds

    /**
     * The app redraws this clock's time once a minute (LCD and LED). A widget can't use an
     * app's fonts, so the launcher can't tick seven-segment digits: they are pictures,
     * swapped by an exact alarm, which needs the user's leave (Alarms & reminders).
     */
    val redrawnEveryMinute: Boolean get() = face.isDigital && digits.segment

    /**
     * The clock as the launcher can show it on its own, when the app may not redraw it:
     * LCD and LED become the Digital face in the phone's own font, colours kept and still
     * without seconds, so the time is never stale. Any other clock is unchanged.
     */
    fun withoutRedraw(): ClockConfig =
        if (redrawnEveryMinute) {
            copy(face = ClockFace.DIGITAL, digitalStyle = DigitalStyle.CLEAN, showSeconds = false)
        } else this

    /**
     * An LCD or LED clock the app may not redraw, as the widget shows it: in the phone's
     * font ([withoutRedraw]), with the line under the clock asking for leave in place of the
     * label, so there is room for it whatever the label setting. This is how those clocks
     * look after an update that brought the redraw, until the user allows it: Android 14
     * and later deny a newly added exact-alarm permission. Any other clock is unchanged.
     */
    fun askingForRedraw(): ClockConfig =
        if (redrawnEveryMinute) withoutRedraw().copy(showLabel = true, labelPlacement = LabelPlacement.BELOW) else this

    fun withPalette(palette: ClockPalette): ClockConfig = copy(
        faceColor   = palette.face,
        markColor   = palette.marks,
        handColor   = palette.hands,
        secondColor = palette.seconds,
    )

    fun withNightPalette(palette: ClockPalette): ClockConfig = copy(
        nightFaceColor   = palette.face,
        nightMarkColor   = palette.marks,
        nightHandColor   = palette.hands,
        nightSecondColor = palette.seconds,
    )

    /**
     * The preset these colours exactly match, or null if they were picked by hand. The
     * background's opacity is a separate setting, so it does not count.
     */
    val matchingPalette: ClockPalette?
        get() = ClockPalette.entries.firstOrNull {
            it.face == (faceColor or OPAQUE) && it.marks == markColor &&
                it.hands == handColor && it.seconds == secondColor
        }

    /** The preset the night colours exactly match, or null if they were picked by hand. */
    val matchingNightPalette: ClockPalette?
        get() = ClockPalette.entries.firstOrNull {
            it.face == (nightFaceColor or OPAQUE) && it.marks == nightMarkColor &&
                it.hands == nightHandColor && it.seconds == nightSecondColor
        }

    /**
     * Hands against the dial, ignoring background transparency. Below 3:1 the time is
     * hard to read at a glance (WCAG's threshold for graphical objects).
     */
    val handsHardToSee: Boolean
        get() = shape != DialShape.NONE && contrastRatio(handColor, faceColor) < 3.0

    /**
     * The day and night backgrounds are close in lightness, so the fade is a change of hue
     * alone, which not everyone can see (red-green colour blindness is about 1 in 12 men).
     */
    val dayAndNightAlike: Boolean
        get() = contrastRatio(faceColor, nightFaceColor) < ALIKE_BELOW

    /** Encodes to a single string for storage. [decode] reads it back. */
    fun encode(): String = listOf(
        "v" to "1",
        "zone" to zoneId,
        "label" to label,
        "showLabel" to showLabel.toString(),
        "labelPlacement" to labelPlacement.id,
        "labelFont" to labelFont.id,
        "face" to face.id,
        "marks" to marks.id,
        "hands" to hands.id,
        "rim" to rim.id,
        "rimColor" to rimColor?.toString().orEmpty(),
        "shape" to shape.id,
        "faceColor" to faceColor.toString(),
        "markColor" to markColor.toString(),
        "handColor" to handColor.toString(),
        "secondColor" to secondColor.toString(),
        "showSeconds" to showSeconds.toString(),
        "hourFormat" to hourFormat.id,
        "date" to date.id,
        "indicator" to indicator.id,
        "timeInDigits" to timeInDigits.id,
        "miniFillColor" to miniFillColor?.toString().orEmpty(),
        "miniTextColor" to miniTextColor?.toString().orEmpty(),
        "miniRimColor" to miniRimColor?.toString().orEmpty(),
        "digitalStyle" to digitalStyle.id,
        "fadeToNight" to fadeToNight.toString(),
        "nightFaceColor" to nightFaceColor.toString(),
        "nightMarkColor" to nightMarkColor.toString(),
        "nightHandColor" to nightHandColor.toString(),
        "nightSecondColor" to nightSecondColor.toString(),
    ).joinToString(SEPARATOR) { (k, v) -> "$k=${escape(v)}" }

    companion object {
        private const val SEPARATOR = "\n"
        private const val LEGACY_DAY_DATE_FACE = "daydate"
        private const val OPAQUE = 0xFF000000.toInt()
        private const val ALIKE_BELOW = 2.0

        /**
         * "Day and night colours" was a sub-dial with a sun or moon on a pale or dark disc.
         * It became the fade; the sun and moon stay so the clock still shows which it is.
         */
        private const val LEGACY_TWO_TONE = "twotone"

        /**
         * Reads a stored config. Missing or unreadable fields fall back to defaults, so
         * an older or partly corrupted record still gives a working clock. Returns null
         * only when there is no usable timezone.
         */
        fun decode(raw: String?): ClockConfig? {
            if (raw.isNullOrBlank()) return null
            val map = raw.split(SEPARATOR).mapNotNull { line ->
                val eq = line.indexOf('=')
                if (eq <= 0) null else line.substring(0, eq) to unescape(line.substring(eq + 1))
            }.toMap()
            val zone = map["zone"]?.takeIf { isKnownZone(it) } ?: return null
            val d = ClockConfig(zoneId = zone)
            // Before the date was a setting, the chronograph always had a date window, the
            // digital face always had "Thu 3 Dec", and a short-lived Day-date face existed:
            // it is now Classic with the day and date.
            val storedFace = map["face"]
            val storedStyle = DigitalStyle.fromId(map["digitalStyle"])
            // Stacked, LCD and LED were styles of the Digital face before they were faces.
            val styleFace = ClockFace.entries.firstOrNull { it.digits != null && it.digits == storedStyle }
            // Minimal, Classic, Bold, Numerals and Chronograph were faces before markings,
            // hands and rim were chosen apart: each became the preset of the same name.
            val legacyStyle = if (storedFace == LEGACY_DAY_DATE_FACE) AnalogueStyle.CLASSIC
                else AnalogueStyle.entries.firstOrNull { it.id == storedFace }
            val face = when {
                legacyStyle != null -> ClockFace.ANALOGUE
                storedFace == ClockFace.DIGITAL.id && styleFace != null -> styleFace
                else -> ClockFace.fromId(storedFace) ?: d.face
            }
            val storedIndicator = map["indicator"]
            val legacyDate = when {
                storedFace == LEGACY_DAY_DATE_FACE -> DateDisplay.DAY_DATE
                storedFace == AnalogueStyle.CHRONOGRAPH.id -> DateDisplay.DATE
                storedFace == ClockFace.DIGITAL.id -> DateDisplay.DAY_DATE
                else -> d.date
            }
            return ClockConfig(
                zoneId      = zone,
                label       = map["label"] ?: d.label,
                showLabel   = map["showLabel"]?.toBooleanStrictOrNull() ?: d.showLabel,
                labelPlacement = LabelPlacement.fromId(map["labelPlacement"]) ?: d.labelPlacement,
                labelFont   = LabelFont.fromId(map["labelFont"]) ?: d.labelFont,
                face        = face,
                marks       = DialMarks.fromId(map["marks"]) ?: legacyStyle?.marks ?: d.marks,
                hands       = HandStyle.fromId(map["hands"]) ?: legacyStyle?.hands ?: d.hands,
                rim         = DialRim.fromId(map["rim"]) ?: legacyStyle?.rim ?: d.rim,
                rimColor    = map["rimColor"]?.toIntOrNull(),
                shape       = DialShape.fromId(map["shape"]) ?: d.shape,
                faceColor   = map["faceColor"]?.toIntOrNull() ?: d.faceColor,
                markColor   = map["markColor"]?.toIntOrNull() ?: d.markColor,
                handColor   = map["handColor"]?.toIntOrNull() ?: d.handColor,
                secondColor = map["secondColor"]?.toIntOrNull() ?: d.secondColor,
                showSeconds = map["showSeconds"]?.toBooleanStrictOrNull() ?: d.showSeconds,
                hourFormat  = HourFormat.fromId(map["hourFormat"]) ?: d.hourFormat,
                date        = map["date"]?.let { DateDisplay.fromId(it) } ?: legacyDate,
                indicator   = if (storedIndicator == LEGACY_TWO_TONE) DayNightIndicator.SUN_MOON
                              else DayNightIndicator.fromId(storedIndicator) ?: d.indicator,
                timeInDigits = TimeInDigits.fromId(map["timeInDigits"]) ?: d.timeInDigits,
                miniFillColor = map["miniFillColor"]?.toIntOrNull(),
                miniTextColor = map["miniTextColor"]?.toIntOrNull(),
                miniRimColor = map["miniRimColor"]?.toIntOrNull(),
                digitalStyle = storedStyle?.takeIf { it.isFont } ?: d.digitalStyle,
                fadeToNight = map["fadeToNight"]?.toBooleanStrictOrNull() ?: (storedIndicator == LEGACY_TWO_TONE),
                nightFaceColor   = map["nightFaceColor"]?.toIntOrNull() ?: d.nightFaceColor,
                nightMarkColor   = map["nightMarkColor"]?.toIntOrNull() ?: d.nightMarkColor,
                nightHandColor   = map["nightHandColor"]?.toIntOrNull() ?: d.nightHandColor,
                nightSecondColor = map["nightSecondColor"]?.toIntOrNull() ?: d.nightSecondColor,
            )
        }

        // A label is free text, so newlines and backslashes are escaped.
        private fun escape(v: String) = v.replace("\\", "\\\\").replace("\n", "\\n")

        private fun unescape(v: String): String {
            val out = StringBuilder()
            var i = 0
            while (i < v.length) {
                val c = v[i]
                if (c == '\\' && i + 1 < v.length) {
                    out.append(if (v[i + 1] == 'n') '\n' else v[i + 1])
                    i += 2
                } else {
                    out.append(c)
                    i++
                }
            }
            return out.toString()
        }
    }
}

/**
 * The built-in faces: the analogue clock, whose look is put together from [DialMarks],
 * [HandStyle] and [DialRim], and the digital ones.
 */
enum class ClockFace(
    val id: String,
    val label: String,
    /** Shows the time as digits (see [digitalLayoutFor]) instead of hands. */
    val isDigital: Boolean = false,
    /** A digital face's own digits; null for Digital, whose font is picked. */
    val digits: DigitalStyle? = null,
) {
    ANALOGUE("analogue", "Analogue"),
    DIGITAL("digital", "Digital", isDigital = true),
    STACKED("stacked", "Stacked", isDigital = true, digits = DigitalStyle.STACKED),
    LCD("lcd", "LCD", isDigital = true, digits = DigitalStyle.LCD),
    LED("led", "LED", isDigital = true, digits = DigitalStyle.LED);

    companion object {
        fun fromId(id: String?) = entries.firstOrNull { it.id == id }
    }
}

/**
 * The markings on an analogue dial. Drawn by tools/generate_clock_faces.py, on a circle or
 * following the squircle's edge ([ClockConfig.squircleDial]); [id] names the drawables.
 */
enum class DialMarks(val id: String, val label: String) {
    NONE("none", "None"),
    DOTS("dots", "Dots"),
    FIVES("fives", "Fives"),
    BATONS("batons", "Batons"),
    MINUTES("minutes", "Minutes"),
    RAILWAY("railway", "Railway"),
    QUARTERS("quarters", "Quarters"),
    NUMERALS("numerals", "Numerals"),
    MINUTE_NUMERALS("minutenumerals", "Minute numerals"),
    PILOT("pilot", "Pilot"),
    CHRONOGRAPH("chronograph", "Chronograph");

    companion object {
        fun fromId(id: String?) = entries.firstOrNull { it.id == id }
    }
}

/**
 * The hands of an analogue clock: hands proper, or shapes that go round in their place
 * (Pointers, Orbit). Drawn by tools/generate_clock_faces.py; [id] names the drawables.
 */
enum class HandStyle(val id: String, val label: String) {
    ROUNDED("rounded", "Rounded"),
    TAPERED("tapered", "Tapered"),
    BLOCK("block", "Block"),
    SLENDER("slender", "Slender"),
    BATON("baton", "Baton"),
    SWORD("sword", "Sword"),
    SKELETON("skeleton", "Skeleton"),
    PADDLE("paddle", "Paddle"),
    SQUIGGLE("squiggle", "Squiggle"),
    POINTERS("pointers", "Pointers"),
    ORBIT("orbit", "Orbit");

    companion object {
        fun fromId(id: String?) = entries.firstOrNull { it.id == id }
    }
}

/** A ring round the edge of an analogue dial, in the markings' colour. */
enum class DialRim(val id: String, val label: String) {
    NONE("none", "None"),
    LINE("line", "Line"),
    BAND("band", "Band");

    companion object {
        fun fromId(id: String?) = entries.firstOrNull { it.id == id }
    }
}

/**
 * Ready-made analogue looks: one tap sets the markings, hands and rim. The first five were
 * faces of their own before the parts were chosen apart, and keep their ids so a stored
 * face of that name reads back as the same look.
 */
enum class AnalogueStyle(
    val id: String,
    val label: String,
    val marks: DialMarks,
    val hands: HandStyle,
    val rim: DialRim = DialRim.NONE,
) {
    MINIMAL("minimal", "Minimal", DialMarks.DOTS, HandStyle.ROUNDED),
    CLASSIC("classic", "Classic", DialMarks.MINUTES, HandStyle.TAPERED),
    BOLD("bold", "Bold", DialMarks.BATONS, HandStyle.BLOCK),
    NUMERALS("numerals", "Numerals", DialMarks.QUARTERS, HandStyle.SLENDER),
    CHRONOGRAPH("chronograph", "Chronograph", DialMarks.CHRONOGRAPH, HandStyle.BATON),
    PILOT("pilot", "Pilot", DialMarks.PILOT, HandStyle.SWORD),
    WALL("wall", "Wall clock", DialMarks.NUMERALS, HandStyle.TAPERED, DialRim.LINE),
    STATION("station", "Station", DialMarks.RAILWAY, HandStyle.BLOCK),
    POP("pop", "Pop", DialMarks.NONE, HandStyle.SQUIGGLE, DialRim.BAND),
    ORBIT("orbit", "Orbit", DialMarks.FIVES, HandStyle.ORBIT, DialRim.LINE),
}

/** How a digital clock writes the hour. */
enum class HourFormat(val id: String, val label: String) {
    SYSTEM("system", "Follow phone"),
    H12("12", "12-hour"),
    H24("24", "24-hour");

    /** Whether the hour reads 1 to 12 with AM/PM, given the phone's own setting. */
    fun isTwelveHour(phoneIs24Hour: Boolean): Boolean = when (this) {
        SYSTEM -> !phoneIs24Hour
        H12 -> true
        H24 -> false
    }

    companion object {
        fun fromId(id: String?) = entries.firstOrNull { it.id == id }
    }
}

/** What date the clock shows, in its own timezone. */
enum class DateDisplay(val id: String, val label: String) {
    NONE("none", "Off"),
    DATE("date", "Date"),
    DAY_DATE("daydate", "Day and date");

    companion object {
        fun fromId(id: String?) = entries.firstOrNull { it.id == id }
    }
}

/**
 * The mini clock: the time in digits towards 6 o'clock on a face with hands ([TimeWindow]),
 * a live TextClock, which the launcher ticks. Labels follow the "Add mini digital clock"
 * heading.
 */
enum class TimeInDigits(val id: String, val label: String) {
    NONE("none", "Off"),

    /** This clock's own time, as the hands show it. */
    CLOCK("clock", "This clock's time"),

    /** The phone's time, whichever timezone it is in. */
    PHONE("phone", "Phone's time");

    companion object {
        fun fromId(id: String?) = entries.firstOrNull { it.id == id }
    }
}

/**
 * A mark beside the date or on a small dial: whether it is day or night there (see
 * [isDaytime]), or the time difference. The fade to night colours is a separate setting.
 */
enum class DayNightIndicator(val id: String, val label: String) {
    NONE("none", "Off"),
    SUN_MOON("sunmoon", "Sun and moon"),
    OFFSET("offset", "Time difference");

    /** Changes at 6:00 and 18:00 there. */
    val followsDaylight: Boolean get() = this == SUN_MOON

    companion object {
        fun fromId(id: String?) = entries.firstOrNull { it.id == id }
    }
}

/**
 * How digits are drawn: the Digital face's fonts ([fonts]), and the digits of the Stacked,
 * LCD and LED faces ([ClockFace.digits]). Each has its own widget layout, since a widget
 * cannot change a view's font. [family] is the android:fontFamily of the digits;
 * [digitEm] and [colonEm] are generous widths of a tabular digit and the colon in that
 * family, used to size the digits so they fit (see [digitalLayoutFor]).
 */
enum class DigitalStyle(
    val id: String,
    val label: String,
    val family: String,
    val digitEm: Float,
    val colonEm: Float,
    /** Hours above minutes, no colon and no seconds. */
    val stacked: Boolean = false,
    /**
     * Seven-segment digits drawn by tools/generate_segment_fonts.py: a font for the in-app
     * previews ([family] names it) and one picture per digit for the widget. Their widths
     * are exact, not estimates.
     */
    val segment: Boolean = false,
    /**
     * How strongly the unlit segments show behind the time ([segmentGhost]), as a share of
     * the time's colour. Zero for none.
     */
    val ghostAlpha: Float = 0f,
) {
    CLEAN("clean", "Clean", "sans-serif", 0.58f, 0.30f),
    THIN("thin", "Thin", "sans-serif-thin", 0.58f, 0.30f),
    BOLD("bold", "Bold", "sans-serif-black", 0.64f, 0.32f),
    CONDENSED("condensed", "Condensed", "sans-serif-condensed", 0.52f, 0.27f),
    SERIF("serif", "Serif", "serif", 0.60f, 0.30f),
    MONO("mono", "Mono", "monospace", 0.62f, 0.62f),
    STACKED("stacked", "Stacked", "sans-serif-black", 0.64f, 0.32f, stacked = true),
    // Advances from tools/generate_segment_fonts.py: digits 520 and the colon 200 of 1000.
    LCD("lcd", "LCD", "segment_lcd", 0.52f, 0.20f, segment = true, ghostAlpha = 0.10f),
    LED("led", "LED", "segment_led", 0.52f, 0.20f, segment = true, ghostAlpha = 0.16f);

    val ghost: Boolean get() = ghostAlpha > 0f

    /** A font for the Digital face, rather than the digits of a face of its own. */
    val isFont: Boolean get() = ClockFace.entries.none { it.digits == this }

    companion object {
        fun fromId(id: String?) = entries.firstOrNull { it.id == id }

        /** The Digital face's choice of font. */
        val fonts: List<DigitalStyle> get() = entries.filter { it.isFont }
    }
}

/** Where a shown label goes. */
enum class LabelPlacement(val id: String, val label: String) {
    BELOW("below", "Under the clock"),
    ON_FACE("face", "On the face");

    companion object {
        fun fromId(id: String?) = entries.firstOrNull { it.id == id }
    }
}

/**
 * Fonts for the label on the face: Android's built-in families, present on every phone
 * (some makers draw them in their own style). [family] is the android:fontFamily name.
 */
enum class LabelFont(val id: String, val label: String, val family: String) {
    SANS("sans", "Sans", "sans-serif-medium"),
    SERIF("serif", "Serif", "serif"),
    CONDENSED("condensed", "Condensed", "sans-serif-condensed"),
    SMALL_CAPS("smallcaps", "Small caps", "sans-serif-smallcaps"),
    MONO("mono", "Mono", "monospace"),
    SCRIPT("script", "Script", "cursive"),
    CASUAL("casual", "Casual", "casual");

    companion object {
        fun fromId(id: String?) = entries.firstOrNull { it.id == id }
    }
}

/** What sits behind the markings. */
enum class DialShape(val id: String, val label: String, val digitalLabel: String) {
    CIRCLE("circle", "Circle", "Pill"),
    ROUNDED("rounded", "Squircle", "Rounded"),
    NONE("none", "None", "None");

    /** What the choice draws on a face: the digital face's panel is a pill, not a circle. */
    fun labelFor(face: ClockFace): String = if (face.isDigital) digitalLabel else label

    companion object {
        fun fromId(id: String?) = entries.firstOrNull { it.id == id }
    }
}

/** Colour presets: one tap sets all four colours. Each keeps the hands at 3:1 or better. */
enum class ClockPalette(
    val label: String,
    val face: Int,
    val marks: Int,
    val hands: Int,
    val seconds: Int,
) {
    PAPER   ("Paper",    0xFFF4EFE6.toInt(), 0xFF3A3632.toInt(), 0xFF2B2826.toInt(), 0xFFC8553D.toInt()),
    MIDNIGHT("Midnight", 0xFF1C2230.toInt(), 0xFFC9CDD6.toInt(), 0xFFF1EFEA.toInt(), 0xFFF2B134.toInt()),
    SAGE    ("Sage",     0xFFDDE5D6.toInt(), 0xFF3D4B37.toInt(), 0xFF2F3A2A.toInt(), 0xFFB5482F.toInt()),
    OCEAN   ("Ocean",    0xFF14424F.toInt(), 0xFFA9D3DB.toInt(), 0xFFEFF7F8.toInt(), 0xFFFF9E7A.toInt()),
    BLUSH   ("Blush",    0xFFF7E1DC.toInt(), 0xFF6B3A3F.toInt(), 0xFF4A2629.toInt(), 0xFF2F6E8E.toInt()),
    MONO    ("Mono",     0xFFFFFFFF.toInt(), 0xFF111111.toInt(), 0xFF111111.toInt(), 0xFF1F6FEB.toInt()),
    NOIR    ("Noir",     0xFF000000.toInt(), 0xFFEDEDED.toInt(), 0xFFFFFFFF.toInt(), 0xFFFF5A4E.toInt()),
    LCD     ("LCD",      0xFFB7C2A0.toInt(), 0xFF2E3A28.toInt(), 0xFF1B2316.toInt(), 0xFF1B2316.toInt()),
    LED     ("LED",      0xFF0A0A0A.toInt(), 0xFFE0584E.toInt(), 0xFFFF2D1F.toInt(), 0xFFFFB02E.toInt()),
}

/** Background opacity, 0..100, from an ARGB colour. */
fun opacityPercent(argb: Int): Int = Math.round(((argb ushr 24) and 0xFF) * 100f / 255f)

/** [argb] with its alpha replaced by [percent] (0..100). */
fun withOpacity(argb: Int, percent: Int): Int {
    val a = Math.round(percent.coerceIn(0, 100) * 255f / 100f)
    return (a shl 24) or (argb and 0x00FFFFFF)
}

/** WCAG 2.x contrast ratio between two colours, alpha ignored. 1.0 to 21.0. */
fun contrastRatio(a: Int, b: Int): Double {
    val la = relativeLuminance(a)
    val lb = relativeLuminance(b)
    return (maxOf(la, lb) + 0.05) / (minOf(la, lb) + 0.05)
}

private fun relativeLuminance(argb: Int): Double {
    fun channel(shift: Int): Double {
        val c = ((argb shr shift) and 0xFF) / 255.0
        return if (c <= 0.03928) c / 12.92 else Math.pow((c + 0.055) / 1.055, 2.4)
    }
    return 0.2126 * channel(16) + 0.7152 * channel(8) + 0.0722 * channel(0)
}
