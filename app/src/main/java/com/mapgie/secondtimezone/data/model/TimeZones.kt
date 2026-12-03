package com.mapgie.secondtimezone.data.model

import java.time.Instant
import java.time.ZoneId
import java.time.ZoneOffset
import java.time.zone.ZoneRulesException

/** One choosable timezone, as shown in the picker. */
data class ZoneChoice(
    val id: String,
    val city: String,
    /** "Europe", "America / Argentina", and so on. */
    val region: String,
    val offsetSeconds: Int,
) {
    val offsetLabel: String get() = formatUtcOffset(offsetSeconds)
}

private val REGIONS = setOf(
    "Africa", "America", "Antarctica", "Arctic", "Asia", "Atlantic",
    "Australia", "Europe", "Indian", "Pacific",
)

/**
 * True for real places ("Europe/Lisbon", "America/Argentina/Salta"), false for
 * aliases and technical ids ("US/Eastern", "Etc/GMT+3", "EST5EDT", "SystemV/...").
 * Keeping only these makes the list one entry per city.
 */
fun isPlaceZone(id: String): Boolean {
    val first = id.substringBefore('/')
    return '/' in id && first in REGIONS
}

/** True when java.time knows [id]. Guards against stored ids a newer tzdata dropped. */
fun isKnownZone(id: String): Boolean = try {
    ZoneId.of(id)
    true
} catch (e: ZoneRulesException) {
    false
} catch (e: java.time.DateTimeException) {
    false
}

/** "America/Argentina/Buenos_Aires" → "Buenos Aires"; "UTC" → "UTC". */
fun cityName(zoneId: String): String = zoneId.substringAfterLast('/').replace('_', ' ')

/** "America/Argentina/Buenos_Aires" → "America / Argentina". */
fun regionName(zoneId: String): String =
    zoneId.substringBeforeLast('/', missingDelimiterValue = "").replace('_', ' ').replace("/", " / ")

/** "UTC", "UTC+1", "UTC-3:30", "UTC+5:45". */
fun formatUtcOffset(offsetSeconds: Int): String {
    if (offsetSeconds == 0) return "UTC"
    val sign = if (offsetSeconds > 0) "+" else "-"
    val abs = kotlin.math.abs(offsetSeconds)
    val h = abs / 3600
    val m = (abs % 3600) / 60
    return if (m == 0) "UTC$sign$h" else "UTC$sign$h:${m.toString().padStart(2, '0')}"
}

/**
 * How [zone] relates to [local] at [at], in words: "Same time as here",
 * "8 hours ahead", "1 hour behind", "5 h 30 min ahead".
 */
fun relativeOffsetLabel(zone: ZoneId, local: ZoneId, at: Instant): String {
    val diff = zone.rules.getOffset(at).totalSeconds - local.rules.getOffset(at).totalSeconds
    if (diff == 0) return "Same time as here"
    val dir = if (diff > 0) "ahead" else "behind"
    val abs = kotlin.math.abs(diff)
    val h = abs / 3600
    val m = (abs % 3600) / 60
    val amount = when {
        m == 0 && h == 1 -> "1 hour"
        m == 0 -> "$h hours"
        h == 0 -> "$m min"
        else -> "$h h $m min"
    }
    return "$amount $dir"
}

/** Offered alongside the places: a clock on plain UTC, with no daylight saving. */
const val UTC_ZONE_ID = "UTC"

/** All place zones plus UTC, sorted west to east by their offset at [at], then by city. */
fun zoneCatalog(
    at: Instant,
    ids: Collection<String> = ZoneId.getAvailableZoneIds(),
): List<ZoneChoice> = ids.asSequence()
    .filter { isPlaceZone(it) || it == UTC_ZONE_ID }
    .map { id ->
        ZoneChoice(
            id = id,
            city = cityName(id),
            region = regionName(id),
            offsetSeconds = ZoneId.of(id).rules.getOffset(at).totalSeconds,
        )
    }
    .sortedWith(compareBy<ZoneChoice> { it.offsetSeconds }.thenBy { it.city })
    .toList()

/**
 * Filters [choices] by a free-text [query]. Matches city, region or full id, ignoring
 * case, underscores and accents ("sao paulo" finds São Paulo's "Sao_Paulo"), or an offset
 * typed as "+5:30", "utc-3" or "gmt+1". City-prefix matches come first.
 */
fun searchZones(choices: List<ZoneChoice>, query: String): List<ZoneChoice> {
    val q = normalise(query)
    if (q.isEmpty()) return choices

    offsetQuery(q)?.let { wanted ->
        return choices.filter { it.offsetSeconds == wanted }
    }

    val matches = choices.filter { c ->
        normalise(c.city).contains(q) || normalise(c.region).contains(q) || normalise(c.id).contains(q)
    }
    val (prefix, rest) = matches.partition { normalise(it.city).startsWith(q) }
    return prefix + rest
}

private fun normalise(s: String): String =
    java.text.Normalizer.normalize(s, java.text.Normalizer.Form.NFD)
        .replace(Regex("\\p{Mn}+"), "")
        .replace('_', ' ')
        .lowercase()
        .trim()

private val OFFSET_RE = Regex("^(?:utc|gmt)?\\s*([+-])\\s*(\\d{1,2})(?::?(\\d{2}))?$")

/** "+5:30" → 19800, "utc-3" → -10800, "gmt+1" → 3600. Null when not an offset. */
internal fun offsetQuery(q: String): Int? {
    if (q == "utc" || q == "gmt") return 0
    val m = OFFSET_RE.matchEntire(q) ?: return null
    val sign = if (m.groupValues[1] == "-") -1 else 1
    val h = m.groupValues[2].toInt()
    val min = m.groupValues[3].ifEmpty { "0" }.toInt()
    if (h > 14 || min >= 60) return null
    return sign * (h * 3600 + min * 60)
}

/** The device zone, or UTC if it cannot be read. */
fun deviceZone(): ZoneId = runCatching { ZoneId.systemDefault() }.getOrDefault(ZoneOffset.UTC)
