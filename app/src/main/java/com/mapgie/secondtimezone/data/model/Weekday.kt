package com.mapgie.secondtimezone.data.model

import java.time.DayOfWeek
import java.time.Instant
import java.time.ZoneId
import java.time.temporal.TemporalAdjusters

/** True when it is Sunday in [zoneId] at [at]. */
fun isSunday(zoneId: String, at: Instant): Boolean =
    at.atZone(ZoneId.of(zoneId)).dayOfWeek == DayOfWeek.SUNDAY

/**
 * The next moment any of [zoneIds] starts or ends a Sunday: when a day-date widget's
 * weekday turns red or back. Null when there are no zones.
 */
fun nextSundayChange(zoneIds: Collection<String>, now: Instant): Instant? =
    zoneIds.distinct().minOfOrNull { id ->
        val today = now.atZone(ZoneId.of(id)).toLocalDate()
        val next = listOf(DayOfWeek.SUNDAY, DayOfWeek.MONDAY).minOf { day ->
            today.with(TemporalAdjusters.next(day))
        }
        next.atStartOfDay(ZoneId.of(id)).toInstant()
    }

private const val DEEP_RED = 0xFFC62828.toInt()
private const val BRIGHT_RED = 0xFFFF6B5E.toInt()

/** The red for Sunday that reads best on [faceColor]: deep on light faces, bright on dark. */
fun sundayRed(faceColor: Int): Int =
    if (contrastRatio(DEEP_RED, faceColor) >= contrastRatio(BRIGHT_RED, faceColor)) DEEP_RED else BRIGHT_RED
