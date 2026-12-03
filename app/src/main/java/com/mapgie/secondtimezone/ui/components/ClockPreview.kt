@file:Suppress("DEPRECATION") // AnalogClock is deprecated as an app view, but it is exactly what the widget hosts.

package com.mapgie.secondtimezone.ui.components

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

/**
 * A live preview of a clock widget: the same platform AnalogClock, drawables and tints
 * the launcher shows, plus the label pill. Ticks on its own. The digital face is drawn
 * with Compose text at the sizes the widget would use.
 */
@Composable
fun ClockPreview(
    config: ClockConfig,
    modifier: Modifier = Modifier,
    showLabelRow: Boolean = true,
) {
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
            AndroidView(
                modifier = Modifier.fillMaxSize(),
                factory = { context ->
                    FrameLayout(context).apply {
                        addView(
                            ImageView(context).apply { scaleType = ImageView.ScaleType.CENTER_INSIDE },
                            FrameLayout.LayoutParams(MATCH_PARENT, MATCH_PARENT),
                        )
                        // The label on the face sits under the hands, as in the widget.
                        addView(
                            TextView(context).apply {
                                gravity = Gravity.CENTER
                                maxLines = 1
                                ellipsize = TextUtils.TruncateAt.END
                                includeFontPadding = false
                            },
                            FrameLayout.LayoutParams(WRAP_CONTENT, WRAP_CONTENT, Gravity.CENTER),
                        )
                        addView(AnalogClock(context), FrameLayout.LayoutParams(MATCH_PARENT, MATCH_PARENT))
                    }
                },
                update = { frame ->
                    val bg = frame.getChildAt(0) as ImageView
                    val faceLabel = frame.getChildAt(1) as TextView
                    val clock = frame.getChildAt(2) as AnalogClock
                    val ctx = frame.context
                    val face = config.face.drawables

                    val shape = config.shape.background
                    if (shape != null) {
                        bg.visibility = View.VISIBLE
                        bg.setImageResource(shape)
                        // As in the widget: opaque tint, opacity through the image alpha.
                        bg.imageTintList = ColorStateList.valueOf(config.faceColor or 0xFF000000.toInt())
                        bg.imageAlpha = android.graphics.Color.alpha(config.faceColor)
                    } else {
                        bg.visibility = View.GONE
                    }

                    val labelGeometry = when {
                        !config.labelOnFace -> null
                        face == null -> faceLabelFor(digitalLayoutOf(config, clockSize.value, is24 = DateFormat.is24HourFormat(ctx)))
                        else -> faceLabelFor(clockSize.value)
                    }
                    if (labelGeometry != null) {
                        val px = ctx.resources.displayMetrics.density
                        faceLabel.visibility = View.VISIBLE
                        faceLabel.text = config.displayLabel
                        faceLabel.typeface = Typeface.create(config.labelFont.family, Typeface.NORMAL)
                        faceLabel.setTextColor(config.markColor)
                        faceLabel.setTextSize(TypedValue.COMPLEX_UNIT_DIP, labelGeometry.textDp)
                        faceLabel.layoutParams = (faceLabel.layoutParams as FrameLayout.LayoutParams).apply {
                            width = (labelGeometry.widthDp * px).toInt()
                        }
                        faceLabel.translationY = -labelGeometry.offsetDp * px
                    } else {
                        faceLabel.visibility = View.GONE
                    }

                    if (face == null) {
                        clock.visibility = View.GONE
                        return@AndroidView
                    }
                    clock.visibility = View.VISIBLE
                    clock.setDial(Icon.createWithResource(ctx, face.dial))
                    clock.setHourHand(Icon.createWithResource(ctx, face.hour))
                    clock.setMinuteHand(Icon.createWithResource(ctx, face.minute))
                    clock.setSecondHand(
                        if (config.showSeconds) Icon.createWithResource(ctx, face.second) else null
                    )
                    clock.dialTintList = ColorStateList.valueOf(config.markColor)
                    clock.hourHandTintList = ColorStateList.valueOf(config.handColor)
                    clock.minuteHandTintList = ColorStateList.valueOf(config.handColor)
                    clock.secondHandTintList = ColorStateList.valueOf(config.secondColor)
                    clock.timeZone = config.zoneId
                },
            )
            // Same geometry as the widget: a square clock area of this size, no label inside it.
            val pad = 2 * WIDGET_PADDING_DP
            if (config.face.isDigital) {
                val is24 = DateFormat.is24HourFormat(LocalContext.current)
                DigitalPreview(config, digitalLayoutOf(config, clockSize.value, is24), config.hourFormat.isTwelveHour(is24))
            }
            if (config.face.hasDateWindow) {
                dateWindowFor(
                    clockSize.value + pad, clockSize.value + pad,
                    showLabel = false, fontScale = 1f, withWeekday = config.face.hasWeekday,
                )?.let { DateWindowPreview(config, it) }
            }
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
                        // Faces that show the weekday themselves leave it out here.
                        text = if (config.face.isDigital || config.face.hasWeekday) {
                            config.displayLabel
                        } else {
                            "${config.displayLabel} · $weekday"
                        },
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

/** The digital face's sizes for a square clock area of [clockDp], no label row inside it. */
private fun digitalLayoutOf(config: ClockConfig, clockDp: Float, is24: Boolean) = digitalLayoutFor(
    clockDp + 2 * WIDGET_PADDING_DP, clockDp + 2 * WIDGET_PADDING_DP,
    showLabel = false, fontScale = 1f,
    showSeconds = config.showSeconds, twelveHour = config.hourFormat.isTwelveHour(is24),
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
            .padding(horizontal = 2.dp, vertical = 1.dp),
    ) {
        if (config.face.hasWeekday && now != null) {
            val sunday = now.dayOfWeek == java.time.DayOfWeek.SUNDAY
            Text(
                text = now.dayOfWeek.getDisplayName(TextStyle.SHORT, Locale.getDefault()).uppercase(Locale.getDefault()),
                color = Color(if (sunday) sundayRed(config.faceColor) else config.markColor),
                fontSize = textSize,
                fontWeight = FontWeight.Medium,
                modifier = Modifier.padding(end = 3.dp),
            )
        }
        Text(
            text = now?.dayOfMonth?.toString().orEmpty(),
            color = Color(config.markColor),
            fontSize = textSize,
            fontWeight = FontWeight.Medium,
            textAlign = TextAlign.Center,
            modifier = Modifier.widthIn(min = (window.textDp * 1.4f).dp),
        )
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
    val patterns = digitalPatterns(config.hourFormat, config.showSeconds)
    val timePattern = if (twelveHour) patterns.time12 else patterns.time24
    val ampmPattern = if (twelveHour) patterns.ampm12 else patterns.ampm24
    val datePattern = remember { DateFormat.getBestDateTimePattern(Locale.getDefault(), "EEEdMMM") }
    val density = LocalDensity.current
    fun size(dp: Float) = with(density) { dp.dp.toSp() }
    val digits = ComposeTextStyle(fontFamily = FontFamily.SansSerif, fontFeatureSettings = "tnum")

    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Row(verticalAlignment = Alignment.Bottom) {
            Text(
                text = DateFormat.format(timePattern, now).toString(),
                color = Color(config.handColor),
                fontSize = size(layout.timeTextDp),
                style = digits,
                maxLines = 1,
            )
            if (ampmPattern.isNotEmpty()) {
                Spacer(Modifier.width(3.dp))
                Text(
                    text = DateFormat.format(ampmPattern, now).toString(),
                    color = Color(config.markColor),
                    fontSize = size(layout.ampmTextDp),
                    fontWeight = FontWeight.Medium,
                    maxLines = 1,
                    modifier = Modifier.padding(bottom = (layout.timeTextDp * 0.12f).dp),
                )
            }
        }
        Spacer(Modifier.height(2.dp))
        Text(
            text = DateFormat.format(datePattern, now).toString(),
            color = Color(config.markColor),
            fontSize = size(layout.dateTextDp),
            fontWeight = FontWeight.Medium,
            maxLines = 1,
        )
    }
}
