package com.mapgie.secondtimezone.data.model

import java.time.Instant
import java.time.LocalTime
import java.time.ZoneId

/** Daytime runs from 6:00 to 18:00 local time there: no location, so no real sunrise. */
private val DAY_START: LocalTime = LocalTime.of(6, 0)
private val DAY_END: LocalTime = LocalTime.of(18, 0)

/** True between 6:00 and 18:00 in [zoneId] at [at]. */
fun isDaytime(zoneId: String, at: Instant): Boolean {
    val t = at.atZone(ZoneId.of(zoneId)).toLocalTime()
    return !t.isBefore(DAY_START) && t.isBefore(DAY_END)
}

/** The next 6:00 or 18:00 in [zoneId] after [now]. */
fun nextDaylightChange(zoneId: String, now: Instant): Instant {
    val zone = ZoneId.of(zoneId)
    val local = now.atZone(zone)
    val candidates = listOf(DAY_START, DAY_END).flatMap { time ->
        listOf(0L, 1L).map { days -> local.toLocalDate().plusDays(days).atTime(time).atZone(zone).toInstant() }
    }
    return candidates.filter { it.isAfter(now) }.min()
}

/**
 * The clock's time against the phone's, as a sub-dial shows it: "+5", "-7", "+5:30",
 * "±0". Plain hyphen for minus.
 */
fun offsetBadge(zone: ZoneId, local: ZoneId, at: Instant): String {
    val diff = zone.rules.getOffset(at).totalSeconds - local.rules.getOffset(at).totalSeconds
    if (diff == 0) return "±0"
    val sign = if (diff > 0) "+" else "-"
    val abs = kotlin.math.abs(diff)
    val h = abs / 3600
    val m = (abs % 3600) / 60
    return if (m == 0) "$sign$h" else "$sign$h:${m.toString().padStart(2, '0')}"
}

/** The next daylight-saving change in either zone after [now], or null if neither has one. */
fun nextOffsetChange(zone: ZoneId, local: ZoneId, now: Instant): Instant? =
    listOfNotNull(
        zone.rules.nextTransition(now)?.instant,
        local.rules.nextTransition(now)?.instant,
    ).minOrNull()

/**
 * The next moment any clock's look changes on its own: Sunday starting or ending for a
 * day-and-date clock, 6:00 or 18:00 for the sun and moon, a step of the dawn or dusk fade,
 * a daylight-saving change for a time difference. Null when no clock needs one.
 */
fun nextWidgetRefresh(configs: Collection<ClockConfig>, deviceZone: ZoneId, now: Instant): Instant? {
    val times = mutableListOf<Instant>()
    nextSundayChange(configs.filter { it.showsWeekday }.map { it.zoneId }, now)?.let(times::add)
    configs.filter { it.indicator.followsDaylight }.map { it.zoneId }.distinct()
        .forEach { times += nextDaylightChange(it, now) }
    configs.filter { it.fadeToNight }.map { it.zoneId }.distinct()
        .forEach { times += nextFadeStep(it, now) }
    configs.filter { it.indicator == DayNightIndicator.OFFSET }.map { it.zoneId }.distinct()
        .forEach { id -> nextOffsetChange(ZoneId.of(id), deviceZone, now)?.let(times::add) }
    return times.minOrNull()
}

/**
 * The day/night sub-dial on an analogue face, in dp: centred [offsetDp] below the dial
 * centre, between the hands' pivot and 6 o'clock, clear of every face's 6 o'clock marker.
 */
data class SubDial(val offsetDp: Float, val diameterDp: Float, val iconDp: Float, val textDp: Float)

/** Sub-dial centre on the 200-unit dial, below the centre; diameter 28 units. */
private const val SUBDIAL_RADIUS_UNITS = 46f
private const val SUBDIAL_DIAMETER_UNITS = 28f
/** A little smaller under the time window, to leave a gap between them ([sixOClockFor]). */
private const val SUBDIAL_UNDER_DIGITS_UNITS = 26f
private const val MIN_SUBDIAL_DP = 16f

/**
 * The sub-dial for an analogue dial of [dialDp], or null when too small to read. Under the
 * time window ([belowTimeWindow]) it keeps its centre and is a little smaller.
 */
fun subDialFor(dialDp: Float, belowTimeWindow: Boolean = false): SubDial? {
    val units = if (belowTimeWindow) SUBDIAL_UNDER_DIGITS_UNITS else SUBDIAL_DIAMETER_UNITS
    val diameter = dialDp * units / 200f
    if (diameter < MIN_SUBDIAL_DP) return null
    return SubDial(
        offsetDp = dialDp * SUBDIAL_RADIUS_UNITS / 200f,
        diameterDp = diameter,
        iconDp = diameter * 0.62f,
        textDp = diameter * 0.40f,
    )
}
