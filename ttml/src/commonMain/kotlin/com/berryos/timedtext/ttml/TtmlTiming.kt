package com.berryos.timedtext.ttml

import kotlin.math.roundToLong

internal data class TtmlTiming(
    val frameRate: Double,
    val subFrameRate: Int,
    val tickRate: Double,
) {
    companion object {
        val DEFAULT: TtmlTiming = TtmlTiming(
            frameRate = DEFAULT_FRAME_RATE.toDouble(),
            subFrameRate = DEFAULT_SUB_FRAME_RATE,
            tickRate = DEFAULT_FRAME_RATE.toDouble(),
        )
    }
}

internal fun parseTtmlTiming(root: XmlElement): TtmlTiming {
    val frameRate = root.parameterAttribute(ATTRIBUTE_FRAME_RATE)?.trim()?.toIntOrNull()
        ?.takeIf { it > 0 } ?: DEFAULT_FRAME_RATE
    val (numerator, denominator) = parseMultiplier(root.parameterAttribute(ATTRIBUTE_FRAME_RATE_MULTIPLIER))
    val subFrameRate = root.parameterAttribute(ATTRIBUTE_SUB_FRAME_RATE)?.trim()?.toIntOrNull()
        ?.takeIf { it > 0 } ?: DEFAULT_SUB_FRAME_RATE
    val effectiveFrameRate = frameRate.toDouble() * numerator / denominator
    val tickRate = root.parameterAttribute(ATTRIBUTE_TICK_RATE)?.trim()?.toDoubleOrNull()
        ?.takeIf { it > 0 } ?: effectiveFrameRate * subFrameRate

    return TtmlTiming(effectiveFrameRate, subFrameRate, tickRate)
}

private fun parseMultiplier(value: String?): Pair<Int, Int> {
    val parts = value?.trim()?.split(WHITESPACE) ?: return 1 to 1
    if (parts.size != 2) return 1 to 1
    val numerator = parts[0].toIntOrNull()?.takeIf { it > 0 } ?: return 1 to 1
    val denominator = parts[1].toIntOrNull()?.takeIf { it > 0 } ?: return 1 to 1
    return numerator to denominator
}

internal fun parseTtmlTime(raw: String, timing: TtmlTiming = TtmlTiming.DEFAULT): Long? {
    val value = raw.trim()
    if (value.isEmpty()) return null
    return parseOffsetTime(value, timing)
        ?: parseFramesClockTime(value, timing)
        ?: parseClockTime(value)
}

private fun parseOffsetTime(value: String, timing: TtmlTiming): Long? {
    val match = OFFSET_TIME.matchEntire(value) ?: return null
    val amount = match.groupValues[1].toDoubleOrNull() ?: return null
    val factor = when (match.groupValues[2]) {
        "h" -> 3_600_000.0
        "m" -> 60_000.0
        "s" -> 1_000.0
        "ms" -> 1.0
        "f" -> if (timing.frameRate > 0) 1_000.0 / timing.frameRate else return null
        else -> if (timing.tickRate > 0) 1_000.0 / timing.tickRate else return null
    }
    return (amount * factor).roundToLong()
}

private fun parseFramesClockTime(value: String, timing: TtmlTiming): Long? {
    val match = FRAMES_CLOCK_TIME.matchEntire(value) ?: return null
    val hours = match.groupValues[1].toLongOrNull() ?: return null
    val minutes = match.groupValues[2].toLongOrNull() ?: return null
    val seconds = match.groupValues[3].toLongOrNull() ?: return null
    val frames = match.groupValues[4].toLongOrNull() ?: return null
    if (timing.frameRate <= 0) return null
    val subFrames = parseSubFrames(match.groupValues[5], timing)
    val frameMillis = (frames + subFrames) / timing.frameRate * 1_000.0
    return hours * 3_600_000 + minutes * 60_000 + seconds * 1_000 + frameMillis.roundToLong()
}

private fun parseSubFrames(digits: String, timing: TtmlTiming): Double {
    if (digits.isEmpty() || timing.subFrameRate <= 0) return 0.0
    val subFrames = digits.toDoubleOrNull() ?: return 0.0
    return subFrames / timing.subFrameRate
}

private fun parseClockTime(value: String): Long? {
    val match = CLOCK_TIME.matchEntire(value) ?: return null
    val first = match.groupValues[1].toLongOrNull() ?: return null
    val second = match.groupValues[2].toLongOrNull() ?: return null
    val third = match.groupValues[3]
    val fraction = parseFraction(match.groupValues[4]) ?: return null
    return if (third.isEmpty()) {
        first * 60_000 + second * 1_000 + fraction
    } else {
        first * 3_600_000 + second * 60_000 + third.toLong() * 1_000 + fraction
    }
}

private fun parseFraction(digits: String): Long? = when (digits.length) {
    0 -> 0L
    1 -> digits.toLongOrNull()?.times(100)
    2 -> digits.toLongOrNull()?.times(10)
    else -> digits.toLongOrNull()
}

private const val DEFAULT_FRAME_RATE = 30
private const val DEFAULT_SUB_FRAME_RATE = 1
private const val ATTRIBUTE_FRAME_RATE = "frameRate"
private const val ATTRIBUTE_FRAME_RATE_MULTIPLIER = "frameRateMultiplier"
private const val ATTRIBUTE_SUB_FRAME_RATE = "subFrameRate"
private const val ATTRIBUTE_TICK_RATE = "tickRate"
private val WHITESPACE = Regex("\\s+")
private val OFFSET_TIME = Regex("(\\d+(?:\\.\\d+)?)(ms|h|m|s|f|t)")
private val FRAMES_CLOCK_TIME = Regex("(\\d{2,}):(\\d{1,2}):(\\d{1,2}):(\\d{1,3})(?:\\.(\\d{1,3}))?")
private val CLOCK_TIME = Regex("(\\d{1,3}):(\\d{1,2})(?::(\\d{1,2}))?(?:\\.(\\d{1,3}))?")
