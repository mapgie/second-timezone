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
 * Stored settings for widgets no longer on the home screen are left out.
 */
fun placedClocks(placedIds: Collection<Int>, configs: Map<Int, ClockConfig>, at: Instant): List<PlacedClock> {
    val (configured, unset) = placedIds.distinct().partition { configs[it] != null }
    val sorted = configured
        .map { PlacedClock(it, configs.getValue(it)) }
        .sortedWith(
            compareBy<PlacedClock> { ZoneId.of(it.config!!.zoneId).rules.getOffset(at).totalSeconds }
                .thenBy { it.config!!.displayLabel.lowercase() }
                .thenBy { it.appWidgetId }
        )
    return sorted + unset.sorted().map { PlacedClock(it, null) }
}
