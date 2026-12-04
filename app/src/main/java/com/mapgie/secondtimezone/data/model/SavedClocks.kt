package com.mapgie.secondtimezone.data.model

import java.time.Instant
import java.time.ZoneId

/**
 * A clock taken off the home screen, kept so it can be placed again (the next trip there).
 * Removing a widget puts its clock away rather than deleting its settings; placing it again
 * from the app takes it back out.
 */
data class SavedClock(
    /** Its storage key, which names it while it is put away. */
    val key: String,
    val config: ClockConfig,
    /** When it was put away, in epoch milliseconds: the newest are listed first. */
    val savedAtMillis: Long,
) {
    /** Encodes for storage: the clock's own encoding, with the time it was put away. */
    fun encode(): String = config.encode() + "\n$SAVED_AT=$savedAtMillis"

    companion object {
        private const val SAVED_AT = "savedAt"

        /**
         * Reads a stored put-away clock, or null when it has no usable timezone. A record
         * without its time reads as the oldest. [ClockConfig.decode] skips the extra line.
         */
        fun decode(key: String, raw: String?): SavedClock? {
            val config = ClockConfig.decode(raw) ?: return null
            val at = raw.orEmpty().lineSequence()
                .firstOrNull { it.startsWith("$SAVED_AT=") }
                ?.substringAfter('=')
                ?.toLongOrNull()
                ?: 0L
            return SavedClock(key, config, at)
        }
    }
}

/** At most this many put-away clocks are kept; older ones are forgotten. */
const val MAX_SAVED_CLOCKS = 20

/** Put-away clocks as the app lists them: the most recently put away first. */
fun newestFirst(saved: Collection<SavedClock>): List<SavedClock> = saved.sortedByDescending { it.savedAtMillis }

/**
 * The put-away clocks once widgets showing [removed] leave the home screen at [nowMillis].
 * Each removed clock goes to the top once, in place of any put-away copy with the same
 * settings, and only the newest [MAX_SAVED_CLOCKS] are kept. [newKey] names each new one.
 */
fun putAway(
    saved: Collection<SavedClock>,
    removed: List<ClockConfig>,
    nowMillis: Long,
    newKey: () -> String,
): List<SavedClock> {
    val incoming = removed.distinct()
    val added = incoming.map { SavedClock(newKey(), it, nowMillis) }
    val kept = newestFirst(saved.filter { it.config !in incoming })
    return (added + kept).take(MAX_SAVED_CLOCKS)
}

/**
 * The line under a put-away clock's name in the app: its city when the name is something
 * else, then how far ahead or behind the phone it is.
 */
fun putAwayCaption(config: ClockConfig, local: ZoneId, at: Instant): String {
    val city = cityName(config.zoneId)
    return listOfNotNull(
        city.takeIf { it != config.displayLabel },
        relativeOffsetLabel(ZoneId.of(config.zoneId), local, at),
    ).joinToString(" · ")
}
