package com.mapgie.secondtimezone.data.model

import java.time.Instant
import java.time.LocalTime
import java.time.ZoneId
import kotlin.math.cbrt
import kotlin.math.pow
import kotlin.math.roundToInt

/*
 * The fade to night colours ([ClockConfig.fadeToNight]). The face fades through dawn and
 * dusk only: over the hour centred on 6:00 and on 18:00 in the clock's timezone, in
 * ten-minute steps, and holds the day or night colours the rest of the time. The widget is
 * redrawn at each step ([nextFadeStep]) by the same inexact alarm as the other changes.
 */

/** The fades begin half an hour before 6:00 and 18:00 and last an hour. */
private val FADE_STARTS: List<LocalTime> = listOf(LocalTime.of(5, 30), LocalTime.of(17, 30))
private const val FADE_MINUTES = 60
private const val FADE_STEPS = 6
private const val STEP_MINUTES = FADE_MINUTES / FADE_STEPS

/**
 * How far into the day it is in [zoneId] at [at]: 1 by day, 0 by night, in between during
 * the hours around 6:00 and 18:00. It moves in ten-minute steps, each taking the value at
 * its middle, so the fade is even on both sides of 6:00 and 18:00.
 */
fun daylight(zoneId: String, at: Instant): Float {
    val minute = at.atZone(ZoneId.of(zoneId)).toLocalTime().toSecondOfDay() / 60
    val (dawn, dusk) = FADE_STARTS.map { it.toSecondOfDay() / 60 }
    fun progress(start: Int): Float? {
        val into = minute - start
        if (into < 0 || into >= FADE_MINUTES) return null
        return (into / STEP_MINUTES + 0.5f) / FADE_STEPS
    }
    progress(dawn)?.let { return it }
    progress(dusk)?.let { return 1f - it }
    return if (minute in dawn + FADE_MINUTES until dusk) 1f else 0f
}

/** The next moment [daylight] changes in [zoneId] after [now]: a step of a fade. */
fun nextFadeStep(zoneId: String, now: Instant): Instant {
    val zone = ZoneId.of(zoneId)
    val today = now.atZone(zone).toLocalDate()
    return (0L..1L).asSequence()
        .flatMap { days -> FADE_STARTS.asSequence().map { today.plusDays(days).atTime(it) } }
        .flatMap { start -> (0..FADE_STEPS).asSequence().map { start.plusMinutes((it * STEP_MINUTES).toLong()) } }
        .map { it.atZone(zone).toInstant() }
        .filter { it.isAfter(now) }
        .min()
}

/** The clock as it looks at [now]: its day colours, its night colours, or a step between. */
fun ClockConfig.shownAt(now: Instant): ClockConfig =
    if (fadeToNight) fadedTo(daylight(zoneId, now)) else this

/**
 * The clock with its colours at [daylight] (1 day, 0 night). The background blends from the
 * day colour to the night one, keeping the day's opacity. The time, markings and second hand
 * do not blend: a colour halfway between dark and light reads on neither. They switch in one
 * step to whichever set's time reads better on the blended background.
 *
 * Some pairs have a band in the middle where neither time reads (red LED digits on mid
 * grey). There the background holds nearer the end whose colours are showing until the
 * time reads at 3:1, and catches up at the next step.
 */
fun ClockConfig.fadedTo(daylight: Float): ClockConfig {
    if (!fadeToNight) return this
    val dayFace = opaque(faceColor)
    val nightFace = opaque(nightFaceColor)
    fun faceAt(t: Float) = blendOklab(dayFace, nightFace, t)
    val toward = 1f - daylight
    val night = when {
        daylight >= 1f -> false
        daylight <= 0f -> true
        else -> faceAt(toward).let { contrastRatio(nightHandColor, it) > contrastRatio(handColor, it) }
    }
    val hands = if (night) nightHandColor else handColor
    val end = if (night) 1f else 0f
    var t = toward
    // Only when the time reads at its own end: colours that never read are flagged in settings.
    if (contrastRatio(hands, faceAt(end)) >= READABLE) {
        while (contrastRatio(hands, faceAt(t)) < READABLE) {
            t = if (night) minOf(1f, t + HOLD_STEP) else maxOf(0f, t - HOLD_STEP)
        }
    }
    val face = withAlpha(faceAt(t), faceColor ushr 24)
    return if (night) {
        copy(faceColor = face, markColor = nightMarkColor, handColor = nightHandColor, secondColor = nightSecondColor)
    } else {
        copy(faceColor = face)
    }
}

/** WCAG's 3:1 for graphical objects, as [ClockConfig.handsHardToSee]. */
private const val READABLE = 3.0
private const val HOLD_STEP = 0.02f

/**
 * [from] blended towards [to] by [t] (0 to 1) in Oklab, so each step changes the lightness
 * by the same amount. A plain RGB blend is close for a light and a dark neutral, but between
 * two different hues it dips darker than either end halfway (red to green passes through
 * olive). Alpha is dropped.
 */
fun blendOklab(from: Int, to: Int, t: Float): Int {
    if (t <= 0f) return from or OPAQUE
    if (t >= 1f) return to or OPAQUE
    val a = toOklab(from)
    val b = toOklab(to)
    return fromOklab(DoubleArray(3) { a[it] + (b[it] - a[it]) * t })
}

private const val OPAQUE = 0xFF000000.toInt()

private fun opaque(argb: Int) = argb or OPAQUE

private fun withAlpha(argb: Int, alpha: Int) = (alpha shl 24) or (argb and 0x00FFFFFF)

/** Oklab lightness of [argb], 0 (black) to 1 (white). */
internal fun oklabLightness(argb: Int): Double = toOklab(argb)[0]

// sRGB to Oklab and back, after Björn Ottosson's reference.
private fun toOklab(argb: Int): DoubleArray {
    fun linear(shift: Int): Double {
        val c = ((argb shr shift) and 0xFF) / 255.0
        return if (c <= 0.04045) c / 12.92 else ((c + 0.055) / 1.055).pow(2.4)
    }
    val r = linear(16)
    val g = linear(8)
    val b = linear(0)
    val l = cbrt(0.4122214708 * r + 0.5363325363 * g + 0.0514459929 * b)
    val m = cbrt(0.2119034982 * r + 0.6806995451 * g + 0.1073969566 * b)
    val s = cbrt(0.0883024619 * r + 0.2817188376 * g + 0.6299787005 * b)
    return doubleArrayOf(
        0.2104542553 * l + 0.7936177850 * m - 0.0040720468 * s,
        1.9779984951 * l - 2.4285922050 * m + 0.4505937099 * s,
        0.0259040371 * l + 0.7827717662 * m - 0.8086757660 * s,
    )
}

private fun fromOklab(lab: DoubleArray): Int {
    val (lightness, a, b) = lab.toList()
    val l = (lightness + 0.3963377774 * a + 0.2158037573 * b).pow(3)
    val m = (lightness - 0.1055613458 * a - 0.0638541728 * b).pow(3)
    val s = (lightness - 0.0894841775 * a - 1.2914855480 * b).pow(3)
    fun channel(linear: Double): Int {
        val c = linear.coerceIn(0.0, 1.0)
        val srgb = if (c <= 0.0031308) 12.92 * c else 1.055 * c.pow(1 / 2.4) - 0.055
        return (srgb * 255).roundToInt().coerceIn(0, 255)
    }
    val r = channel(4.0767416621 * l - 3.3077115913 * m + 0.2309699292 * s)
    val g = channel(-1.2684380046 * l + 2.6097574011 * m - 0.3413193965 * s)
    val bl = channel(-0.0041960863 * l - 0.7034186147 * m + 1.7076147010 * s)
    return OPAQUE or (r shl 16) or (g shl 8) or bl
}
