package com.mapgie.secondtimezone.data.model

import java.time.Instant
import java.time.ZoneId

/** One row in the app's list of clocks on the home screen. */
data class PlacedClock(
    val appWidgetId: Int,
    /** Null for a widget that was placed but never set up. */
    val config: ClockConfig?,
)

/**
 * The clocks to list: every widget the launcher reports, west to east by the clock's
 * offset at [at], then by label. Widgets with no settings go last, oldest first.
 * Stored settings for widgets no longer on the home screen are left out, and so are
 * widgets taken off the board ([hidden]): ids a launcher reports though nothing shows them.
 */
fun placedClocks(
    placedIds: Collection<Int>,
    configs: Map<Int, ClockConfig>,
    at: Instant,
    hidden: Set<Int> = emptySet(),
): List<PlacedClock> {
    val (configured, unset) = placedIds.distinct().filterNot { it in hidden }.partition { configs[it] != null }
    val sorted = configured
        .map { PlacedClock(it, configs.getValue(it)) }
        .sortedWith(
            compareBy<PlacedClock> { ZoneId.of(it.config!!.zoneId).rules.getOffset(at).totalSeconds }
                .thenBy { it.config!!.displayLabel.lowercase() }
                .thenBy { it.appWidgetId }
        )
    return sorted + unset.sorted().map { PlacedClock(it, null) }
}

/** The smallest side (dp) a clock is drawn at on the app's board. */
const val BOARD_MIN_CLOCK_DP = 150f

/** The largest side (dp) a clock is drawn at on the app's board, so one clock is not a wall. */
const val BOARD_MAX_CLOCK_DP = 320f

/**
 * How many clocks sit side by side on the board in a row [widthDp] wide: as many as fit
 * at [BOARD_MIN_CLOCK_DP], but never more than there are clocks, so one or two clocks
 * are drawn large.
 */
fun boardColumns(widthDp: Float, clocks: Int): Int {
    val fit = (widthDp / BOARD_MIN_CLOCK_DP).toInt().coerceAtLeast(1)
    return clocks.coerceIn(1, fit)
}

/**
 * The line under a clock on the board. It names the clock only when the clock itself
 * doesn't show its label, adds the city when the label is something else, and ends with
 * how far ahead or behind the phone the clock is.
 */
fun boardCaption(config: ClockConfig, local: ZoneId, at: Instant): String {
    val city = cityName(config.zoneId)
    val parts = buildList {
        if (!config.showLabel) add(config.displayLabel)
        if (config.displayLabel != city) add(city)
        add(relativeOffsetLabel(ZoneId.of(config.zoneId), local, at))
    }
    return parts.joinToString(" · ")
}
