@file:Suppress("DEPRECATION") // AnalogClock is deprecated as an app view, but it is exactly what the widget hosts.

package com.mapgie.secondtimezone.ui.components

import android.content.res.ColorStateList
import android.graphics.drawable.Icon
import android.view.View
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
import androidx.compose.foundation.border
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
 * the launcher shows, plus the label pill. Ticks on its own.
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
            contentDescription = "Preview: analogue clock showing the time in ${config.displayLabel}"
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
                        addView(AnalogClock(context), FrameLayout.LayoutParams(MATCH_PARENT, MATCH_PARENT))
                    }
                },
                update = { frame ->
                    val bg = frame.getChildAt(0) as ImageView
                    val clock = frame.getChildAt(1) as AnalogClock
                    val ctx = frame.context
                    val face = config.face.drawables

                    val shape = config.shape.background
                    if (shape != null) {
                        bg.visibility = View.VISIBLE
                        bg.setImageResource(shape)
                        bg.imageTintList = ColorStateList.valueOf(config.faceColor)
                    } else {
                        bg.visibility = View.GONE
                    }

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
            if (config.face.hasDateWindow) {
                // Same geometry as the widget: a square clock area of this size, no label inside it.
                val pad = 2 * WIDGET_PADDING_DP
                dateWindowFor(clockSize.value + pad, clockSize.value + pad, showLabel = false, fontScale = 1f)
                    ?.let { DateWindowPreview(config, it) }
            }
        }

        if (showLabelRow && config.showLabel) {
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
                        text = "${config.displayLabel} · $weekday",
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

@Composable
private fun DateWindowPreview(config: ClockConfig, window: DateWindow) {
    val day = remember(config.zoneId) {
        runCatching { ZonedDateTime.now(java.time.ZoneId.of(config.zoneId)).dayOfMonth.toString() }
            .getOrDefault("")
    }
    val textSize = with(LocalDensity.current) { window.textDp.dp.toSp() }
    Text(
        text = day,
        color = Color(config.markColor),
        fontSize = textSize,
        fontWeight = FontWeight.Medium,
        textAlign = TextAlign.Center,
        modifier = Modifier
            .offset(x = window.offsetDp.dp)
            .border(1.dp, Color(config.markColor), RoundedCornerShape(2.dp))
            .widthIn(min = (window.textDp * 1.4f).dp)
            .padding(horizontal = 2.dp, vertical = 1.dp),
    )
}
