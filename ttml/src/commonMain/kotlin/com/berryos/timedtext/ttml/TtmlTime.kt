package com.berryos.timedtext.ttml

import kotlin.math.roundToLong

internal fun parseTtmlTime(raw: String): Long? {
    val value = raw.trim()
    if (value.isEmpty()) return null
    return parseOffsetTime(value) ?: parseClockTime(value)
}

private fun parseOffsetTime(value: String): Long? {
    val match = OFFSET_TIME.matchEntire(value) ?: return null
    val amount = match.groupValues[1].toDoubleOrNull() ?: return null
    val factor = when (match.groupValues[2]) {
        "h" -> 3_600_000.0
        "m" -> 60_000.0
        "s" -> 1_000.0
        else -> 1.0
    }
    return (amount * factor).roundToLong()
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

private val OFFSET_TIME = Regex("(\\d+(?:\\.\\d+)?)(ms|h|m|s)")
private val CLOCK_TIME = Regex("(\\d{1,3}):(\\d{1,2})(?::(\\d{1,2}))?(?:\\.(\\d{1,3}))?")
