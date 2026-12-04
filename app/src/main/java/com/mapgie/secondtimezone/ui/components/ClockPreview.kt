@file:Suppress("DEPRECATION") // AnalogClock is deprecated as an app view, but it is exactly what the widget hosts.

package com.mapgie.secondtimezone.ui.components

import android.content.Context
import android.content.res.ColorStateList
import android.graphics.drawable.Icon
import android.graphics.Typeface
import android.text.TextUtils
import android.util.TypedValue
import android.view.Gravity
import android.view.View
import android.view.ViewGroup.LayoutParams.WRAP_CONTENT
import android.widget.TextView
import android.view.ViewGroup.LayoutParams.MATCH_PARENT
import android.widget.AnalogClock
import android.widget.FrameLayout
import android.widget.ImageView
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import com.mapgie.secondtimezone.data.model.ClockConfig
import com.mapgie.secondtimezone.data.model.DigitalLayout
import com.mapgie.secondtimezone.data.model.digitalLayoutFor
import com.mapgie.secondtimezone.data.model.digitalPatterns
import com.mapgie.secondtimezone.data.model.faceLabelFor
import com.mapgie.secondtimezone.data.model.sundayRed
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.TextStyle as ComposeTextStyle
import android.text.format.DateFormat
import java.util.Calendar
import java.util.TimeZone
import kotlinx.coroutines.delay
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.widthIn
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import com.mapgie.secondtimezone.data.model.DateWindow
import com.mapgie.secondtimezone.data.model.WIDGET_PADDING_DP
import com.mapgie.secondtimezone.data.model.dateWindowFor
import com.mapgie.secondtimezone.widget.background
import com.mapgie.secondtimezone.widget.drawables
import java.time.ZonedDateTime
import java.time.format.TextStyle
import java.util.Locale
import androidx.compose.material3.Icon as MaterialIcon
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.TextUnit
import androidx.compose.foundation.layout.size
import com.mapgie.secondtimezone.R
import com.mapgie.secondtimezone.data.model.DateDisplay
import com.mapgie.secondtimezone.data.model.DayNightIndicator
import com.mapgie.secondtimezone.data.model.TimeWindow
import com.mapgie.secondtimezone.data.model.sixOClockFor
import com.mapgie.secondtimezone.data.model.timeWindowPatterns
import com.mapgie.secondtimezone.widget.indicatorLook
import com.mapgie.secondtimezone.widget.IndicatorLook
import com.mapgie.secondtimezone.data.model.DigitalArrangement
import com.mapgie.secondtimezone.widget.typeface
import com.mapgie.secondtimezone.data.model.ghostColor
import com.mapgie.secondtimezone.data.model.segmentGhost
import com.mapgie.secondtimezone.data.model.fadedTo
import com.mapgie.secondtimezone.data.model.shownAt
import java.time.Instant

/**
 * A live preview of a clock widget: the same platform AnalogClock, drawables and tints
 * the launcher shows, with the label, date window, day/night sub-dial and time window
 * placed by the same arithmetic, plus the label pill. Ticks on its own. The digital face is drawn
 * with Compose text at the sizes the widget would use.
 *
 * A clock that fades to its night colours shows the colours of the moment there, or those
 * at [daylight] (1 day, 0 night) when given, so the settings can show the end being edited.
 *
 * The LCD and LED faces need the app to redraw them on the home screen. Where the preview
 * stands for a placed clock, pass [redrawAllowed] so that without leave it shows what the
 * home screen will: the time in the phone's font ([ClockConfig.withoutRedraw]).
 */
@Composable
fun ClockPreview(
    config: ClockConfig,
    modifier: Modifier = Modifier,
    showLabelRow: Boolean = true,
    daylight: Float? = null,
    redrawAllowed: Boolean = true,
) {
    // The fade moves in steps of ten minutes: a look each minute is plenty.
    val minute by produceState(Instant.now(), config.fadeToNight) {
        while (config.fadeToNight) {
            delay(60_000 - System.currentTimeMillis() % 60_000)
            value = Instant.now()
        }
    }
    val shown = if (daylight != null) config.fadedTo(daylight) else config.shownAt(minute)
    ShownClock(if (redrawAllowed) shown else shown.withoutRedraw(), modifier, showLabelRow)
}

@Composable
private fun ShownClock(config: ClockConfig, modifier: Modifier, showLabelRow: Boolean) {
    Column(
        modifier = modifier.clearAndSetSemantics {
            role = Role.Image
            val kind = if (config.face.isDigital) "digital" else "analogue"
            contentDescription = "Preview: $kind clock showing the time in ${config.displayLabel}"
        },
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(1f),
            contentAlignment = Alignment.Center,
        ) {
            val clockSize = maxWidth
            // Same geometry as the widget: a square clock area of this size, no label inside it.
            val area = clockSize.value + 2 * WIDGET_PADDING_DP
            AndroidView(
                modifier = Modifier.fillMaxSize(),
                factory = { context -> previewFrame(context) },
                update = { frame -> updateFrame(frame, config, clockSize.value) },
            )
            if (config.face.isDigital) {
                val is24 = DateFormat.is24HourFormat(LocalContext.current)
                DigitalPreview(config, digitalLayoutOf(config, clockSize.value, is24), config.hourFormat.isTwelveHour(is24))
            }
            if (config.hasDateWindow) {
                dateWindowFor(area, area, showLabel = false, fontScale = 1f, withWeekday = config.showsWeekday)
                    ?.let { DateWindowPreview(config, it) }
            }
            sixOClockFor(config, clockSize.value).timeWindow?.let { TimeWindowPreview(config, it) }
            // The hands come last, so they sweep over the windows, as on the widget.
            AndroidView(
                modifier = Modifier.fillMaxSize(),
                factory = { context -> AnalogClock(context) },
                update = { clock -> updateClock(clock, config) },
            )
        }

        if (showLabelRow && config.labelBelow) {
            val pill = if (config.shape.background != null) Color(config.faceColor) else Color.Transparent
            val weekday = runCatching {
                ZonedDateTime.now(java.time.ZoneId.of(config.zoneId))
                    .dayOfWeek.getDisplayName(TextStyle.SHORT, Locale.getDefault())
            }.getOrDefault("")
            Box(
                modifier = Modifier
                    .padding(top = 6.dp)
                    .background(pill, RoundedCornerShape(50))
                    .padding(horizontal = 12.dp, vertical = 3.dp),
            ) {
                Row(horizontalArrangement = Arrangement.Center) {
                    Text(
                        // A clock that shows the weekday itself leaves it out here.
                        text = if (config.showsWeekday) config.displayLabel else "${config.displayLabel} · $weekday",
                        color = Color(config.markColor),
                        style = MaterialTheme.typography.labelLarge,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
    }
}

// Children of the preview frame, bottom to top, as in widget_clock.xml. The date window,
// the time window and the AnalogClock follow it as views of their own, in that order.
private const val BG = 0
private const val RIM = 1
private const val FACE_LABEL = 2
private const val SUB_BG = 3
private const val SUB_ICON = 4
private const val SUB_TEXT = 5

private fun previewFrame(context: Context) = FrameLayout(context).apply {
    val centred = { FrameLayout.LayoutParams(WRAP_CONTENT, WRAP_CONTENT, Gravity.CENTER) }
    addView(
        ImageView(context).apply { scaleType = ImageView.ScaleType.CENTER_INSIDE },
        FrameLayout.LayoutParams(MATCH_PARENT, MATCH_PARENT),
    )
    addView(
        ImageView(context).apply { scaleType = ImageView.ScaleType.CENTER_INSIDE },
        FrameLayout.LayoutParams(MATCH_PARENT, MATCH_PARENT),
    )
    addView(
        TextView(context).apply {
            gravity = Gravity.CENTER
            maxLines = 1
            ellipsize = TextUtils.TruncateAt.END
            includeFontPadding = false
        },
        centred(),
    )
    addView(ImageView(context).apply { scaleType = ImageView.ScaleType.FIT_XY }, centred())
    addView(ImageView(context).apply { scaleType = ImageView.ScaleType.FIT_CENTER }, centred())
    addView(
        TextView(context).apply {
            includeFontPadding = false
            maxLines = 1
            typeface = Typeface.create("sans-serif-medium", Typeface.NORMAL)
        },
        centred(),
    )
}

private fun updateFrame(frame: FrameLayout, config: ClockConfig, clockDp: Float) {
    val ctx = frame.context
    val px = ctx.resources.displayMetrics.density
    val bg = frame.getChildAt(BG) as ImageView
    val rim = frame.getChildAt(RIM) as ImageView
    val faceLabel = frame.getChildAt(FACE_LABEL) as TextView
    val subBg = frame.getChildAt(SUB_BG) as ImageView
    val subIcon = frame.getChildAt(SUB_ICON) as ImageView
    val subText = frame.getChildAt(SUB_TEXT) as TextView
    val face = config.drawables

    // The digital face draws its own panel (DigitalPreview), fitted around the time.
    val shape = if (config.face.isDigital) null else config.shape.background
    if (shape != null) {
        bg.visibility = View.VISIBLE
        bg.setImageResource(shape)
        // As in the widget: opaque tint, opacity through the image alpha.
        bg.imageTintList = ColorStateList.valueOf(config.faceColor or 0xFF000000.toInt())
        bg.imageAlpha = android.graphics.Color.alpha(config.faceColor)
    } else {
        bg.visibility = View.GONE
    }

    val rimShape = face?.rim
    if (rimShape != null) {
        rim.visibility = View.VISIBLE
        rim.setImageResource(rimShape)
        rim.imageTintList = ColorStateList.valueOf(config.markColor)
    } else {
        rim.visibility = View.GONE
    }

    fun View.size(dp: Float) {
        layoutParams = (layoutParams as FrameLayout.LayoutParams).apply {
            width = (dp * px).toInt()
            height = (dp * px).toInt()
        }
    }

    // The digital face writes its label in its own column (DigitalPreview).
    val label = if (config.labelOnFace && face != null) faceLabelFor(clockDp) else null
    if (label != null) {
        faceLabel.visibility = View.VISIBLE
        faceLabel.text = config.displayLabel
        faceLabel.typeface = Typeface.create(config.labelFont.family, Typeface.NORMAL)
        faceLabel.setTextColor(config.markColor)
        faceLabel.setTextSize(TypedValue.COMPLEX_UNIT_DIP, label.textDp)
        faceLabel.layoutParams = (faceLabel.layoutParams as FrameLayout.LayoutParams).apply {
            width = (label.widthDp * px).toInt()
        }
        faceLabel.translationY = -label.offsetDp * px
    } else {
        faceLabel.visibility = View.GONE
    }

    val sub = sixOClockFor(config, clockDp).subDial
    if (sub != null) {
        val look = indicatorLook(config, Instant.now())
        subBg.visibility = View.VISIBLE
        subBg.setImageResource(R.drawable.indicator_ring)
        subBg.imageTintList = ColorStateList.valueOf(look.background)
        subBg.size(sub.diameterDp)
        subBg.translationY = sub.offsetDp * px
        if (look.text != null) {
            subIcon.visibility = View.GONE
            subText.visibility = View.VISIBLE
            subText.text = look.text
            subText.setTextColor(look.foreground)
            subText.setTextSize(TypedValue.COMPLEX_UNIT_DIP, sub.textDp)
            subText.translationY = sub.offsetDp * px
        } else {
            subText.visibility = View.GONE
            subIcon.visibility = View.VISIBLE
            subIcon.setImageResource(look.icon)
            subIcon.imageTintList = ColorStateList.valueOf(look.foreground)
            subIcon.size(sub.iconDp)
            subIcon.translationY = sub.offsetDp * px
        }
    } else {
        subBg.visibility = View.GONE
        subIcon.visibility = View.GONE
        subText.visibility = View.GONE
    }
}

private fun updateClock(clock: AnalogClock, config: ClockConfig) {
    val ctx = clock.context
    val face = config.drawables
    if (face == null) {
        clock.visibility = View.GONE
        return
    }
    clock.visibility = View.VISIBLE
    clock.setDial(Icon.createWithResource(ctx, face.dial))
    clock.setHourHand(Icon.createWithResource(ctx, face.hour))
    clock.setMinuteHand(Icon.createWithResource(ctx, face.minute))
    clock.setSecondHand(if (config.secondsShown) Icon.createWithResource(ctx, face.second) else null)
    clock.dialTintList = ColorStateList.valueOf(config.markColor)
    clock.hourHandTintList = ColorStateList.valueOf(config.handColor)
    clock.minuteHandTintList = ColorStateList.valueOf(config.handColor)
    clock.secondHandTintList = ColorStateList.valueOf(config.secondColor)
    clock.timeZone = config.zoneId
}

/** The digital face's sizes for a square clock area of [clockDp]; the label row is drawn below it. */
private fun digitalLayoutOf(config: ClockConfig, clockDp: Float, is24: Boolean) = digitalLayoutFor(
    if (config.labelBelow) config.copy(showLabel = false) else config,
    clockDp + 2 * WIDGET_PADDING_DP, clockDp + 2 * WIDGET_PADDING_DP,
    fontScale = 1f, twelveHour = config.hourFormat.isTwelveHour(is24),
)

@Composable
private fun DateWindowPreview(config: ClockConfig, window: DateWindow) {
    val now = remember(config.zoneId) {
        runCatching { ZonedDateTime.now(java.time.ZoneId.of(config.zoneId)) }.getOrNull()
    }
    val textSize = with(LocalDensity.current) { window.textDp.dp.toSp() }
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .offset(x = window.offsetDp.dp)
            .border(1.dp, Color(config.markColor), RoundedCornerShape(2.dp))
            .padding(horizontal = window.sidePaddingDp.dp, vertical = 1.dp),
    ) {
        if (config.showsWeekday && now != null) {
            val sunday = now.dayOfWeek == java.time.DayOfWeek.SUNDAY
            Text(
                text = now.dayOfWeek.getDisplayName(TextStyle.SHORT, Locale.getDefault()).uppercase(Locale.getDefault()),
                color = Color(if (sunday) sundayRed(config.faceColor) else config.markColor),
                fontSize = textSize,
                fontWeight = FontWeight.Medium,
                modifier = Modifier.padding(end = window.gapDp.dp),
            )
        }
        val day = Modifier.let { if (config.showsWeekday) it else it.width(window.dayOnlyWidthDp.dp) }
        Text(
            text = now?.dayOfMonth?.toString().orEmpty(),
            color = Color(config.markColor),
            fontSize = textSize,
            fontWeight = FontWeight.Medium,
            textAlign = TextAlign.Center,
            modifier = day,
        )
    }
}

/** The time in digits towards 6 o'clock, as the widget's TextClocks show it. */
@Composable
private fun TimeWindowPreview(config: ClockConfig, window: TimeWindow) {
    val zone = config.timeWindowZoneId
    // Ticks on the minute, like the widget's TextClock. No zone: the phone's own.
    val now by produceState(Calendar.getInstance(), zone) {
        while (true) {
            value = if (zone != null) Calendar.getInstance(TimeZone.getTimeZone(zone)) else Calendar.getInstance()
            delay(60_000 - System.currentTimeMillis() % 60_000)
        }
    }
    val twelveHour = config.hourFormat.isTwelveHour(DateFormat.is24HourFormat(LocalContext.current))
    val patterns = timeWindowPatterns(config.hourFormat)
    val time = DateFormat.format(if (twelveHour) patterns.time12 else patterns.time24, now).toString()
    val ampm = DateFormat.format(if (twelveHour) patterns.ampm12 else patterns.ampm24, now).toString()
    val density = LocalDensity.current
    fun size(dp: Float) = with(density) { dp.dp.toSp() }
    Row(
        modifier = Modifier
            .offset(y = window.offsetDp.dp)
            .background(config.miniFillColor?.let { Color(it) } ?: Color.Transparent, RoundedCornerShape(2.dp))
            .border(1.dp, Color(config.miniRim), RoundedCornerShape(2.dp))
            .padding(horizontal = window.sidePaddingDp.dp, vertical = 1.dp),
    ) {
        Text(
            text = time,
            color = Color(config.miniText),
            fontSize = size(window.textDp),
            fontWeight = FontWeight.Medium,
            modifier = Modifier.alignByBaseline(),
        )
        if (ampm.isNotEmpty()) {
            Text(
                text = ampm,
                color = Color(config.miniText),
                fontSize = size(window.ampmTextDp),
                fontWeight = FontWeight.Medium,
                modifier = Modifier.alignByBaseline(),
            )
        }
    }
}

@Composable
private fun DigitalPreview(config: ClockConfig, layout: DigitalLayout, twelveHour: Boolean) {
    // Ticks on the second, like the widget's TextClocks.
    val now by produceState(Calendar.getInstance(), config.zoneId) {
        while (true) {
            value = Calendar.getInstance(TimeZone.getTimeZone(config.zoneId))
            delay(1000 - System.currentTimeMillis() % 1000)
        }
    }
    val style = config.digits
    val patterns = digitalPatterns(config.hourFormat, config.secondsShown, style)
    val timePattern = if (twelveHour) patterns.time12 else patterns.time24
    val ampmPattern = if (twelveHour) patterns.ampm12 else patterns.ampm24
    val datePattern = remember { DateFormat.getBestDateTimePattern(Locale.getDefault(), "dMMM") }
    val density = LocalDensity.current
    fun size(dp: Float) = with(density) { dp.dp.toSp() }
    val context = LocalContext.current
    val digitFamily = remember(style) { FontFamily(style.typeface(context)) }
    val digits = ComposeTextStyle(
        fontFamily = digitFamily,
        fontFeatureSettings = "tnum",
        lineHeight = if (style.stacked) size(layout.timeTextDp * STACKED_LINE_HEIGHT_PREVIEW) else TextUnit.Unspecified,
    )
    val label = if (config.labelOnFace) faceLabelFor(layout) else null
    val nowInstant = Instant.ofEpochMilli(now.timeInMillis)

    // One centred column on the panel, as in the widget: label, time, date line.
    val panel = if (config.shape.background != null) Color(config.faceColor) else Color.Transparent
    Column(
        modifier = Modifier
            .size(layout.panelWidthDp.dp, layout.panelHeightDp.dp)
            .background(panel, RoundedCornerShape(layout.cornerDp.dp)),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        if (label != null) {
            val labelFamily = remember(config.labelFont) { FontFamily(Typeface.create(config.labelFont.family, Typeface.NORMAL)) }
            Text(
                text = config.displayLabel,
                color = Color(config.markColor),
                fontSize = size(label.textDp),
                fontFamily = labelFamily,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.Center,
                modifier = Modifier
                    .widthIn(max = label.widthDp.dp)
                    .padding(bottom = label.offsetDp.dp),
            )
        }
        val beside = layout.arrangement == DigitalArrangement.SIDES
        val hasDate = config.date != DateDisplay.NONE
        val hasIndicator = config.indicator != DayNightIndicator.NONE
        val look = if (hasIndicator) indicatorLook(config, nowInstant) else null
        val sunday = now.get(Calendar.DAY_OF_WEEK) == Calendar.SUNDAY
        val weekdayColor = Color(if (sunday) sundayRed(config.faceColor) else config.markColor)

        @Composable
        fun Small(text: String, dp: Float, color: Color = Color(config.markColor), modifier: Modifier = Modifier) = Text(
            text = text,
            color = color,
            fontSize = size(dp),
            fontWeight = FontWeight.Medium,
            maxLines = 1,
            modifier = modifier,
        )

        @Composable
        fun Indicator(look: IndicatorLook, dp: Float, modifier: Modifier = Modifier) {
            if (look.text != null) {
                Small(look.text, dp, Color(look.foreground), modifier)
            } else {
                MaterialIcon(
                    painter = painterResource(look.icon),
                    contentDescription = null,
                    tint = Color(look.foreground),
                    modifier = modifier
                        .size((dp * 1.3f).dp)
                        .padding(2.dp),
                )
            }
        }

        val rowAlignment = if (style.stacked || beside) Alignment.CenterVertically else Alignment.Bottom
        Row(verticalAlignment = rowAlignment) {
            // Beside the time, as on a wall clock: weekday over AM/PM.
            if (beside && (config.showsWeekday || twelveHour)) {
                Column(Modifier.padding(end = layout.sideGapDp.dp)) {
                    if (config.showsWeekday) {
                        Small(DateFormat.format("EEE", now).toString().uppercase(Locale.getDefault()), layout.sideTextDp, weekdayColor)
                    }
                    if (twelveHour) Small(DateFormat.format("a", now).toString().uppercase(Locale.getDefault()), layout.sideTextDp)
                }
            }
            // Segment styles: the time end-aligned over its unlit segments, as in the widget.
            Box(contentAlignment = Alignment.CenterEnd) {
                if (style.ghost) {
                    Text(
                        text = segmentGhost(config.secondsShown, twelveHour),
                        color = Color(ghostColor(config.handColor, style.ghostAlpha)),
                        fontSize = size(layout.timeTextDp),
                        style = digits,
                        maxLines = 1,
                    )
                }
                Text(
                    text = DateFormat.format(timePattern, now).toString(),
                    color = Color(config.handColor),
                    fontSize = size(layout.timeTextDp),
                    style = digits,
                    textAlign = TextAlign.Center,
                    maxLines = if (style.stacked) 2 else 1,
                )
            }
            if (!beside && ampmPattern.isNotEmpty()) {
                Spacer(Modifier.width(3.dp))
                Small(
                    DateFormat.format(ampmPattern, now).toString(),
                    layout.ampmTextDp,
                    modifier = Modifier.padding(bottom = if (style.stacked) 0.dp else (layout.timeTextDp * 0.12f).dp),
                )
            }
            // Indicator over date.
            if (beside && (hasDate || hasIndicator)) {
                Column(Modifier.padding(start = layout.sideGapDp.dp)) {
                    if (look != null) Indicator(look, layout.sideTextDp)
                    if (hasDate) Small(DateFormat.format(datePattern, now).toString().uppercase(Locale.getDefault()), layout.sideTextDp)
                }
            }
        }
        if (!beside && (hasDate || hasIndicator)) {
            Spacer(Modifier.height(2.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                if (look != null) {
                    Indicator(look, layout.dateTextDp, Modifier.padding(end = if (look.text != null) 6.dp else 4.dp))
                }
                if (config.showsWeekday) {
                    Small(DateFormat.format("EEE", now).toString(), layout.dateTextDp, weekdayColor, Modifier.padding(end = 4.dp))
                }
                if (hasDate) Small(DateFormat.format(datePattern, now).toString(), layout.dateTextDp)
            }
        }
    }
}

/** Matches lineSpacingMultiplier 0.82 on the widget's stacked digits (about 0.95 of the size). */
private const val STACKED_LINE_HEIGHT_PREVIEW = 0.95f
