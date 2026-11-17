package com.berryos.timedtext.lrc

import com.berryos.timedtext.TimedTextDocument
import com.berryos.timedtext.TimedTextLine

internal fun parseLrc(text: String): LrcDocument {
    val tags = linkedMapOf<String, MutableList<String>>()
    val lines = ArrayList<TimedTextLine>()

    text.removePrefix(BOM).split(LINE_BREAK).forEach { rawLine ->
        val line = rawLine.trimEnd('\r')
        val idTag = ID_TAG.matchEntire(line.trim())
        if (idTag != null) {
            val key = idTag.groupValues[1].lowercase()
            tags.getOrPut(key) { mutableListOf() } += idTag.groupValues[2]
            return@forEach
        }
        lines += parseLyricLine(line)
    }

    lines.sortBy(TimedTextLine::beginMs)
    val metadata = LrcMetadata(tags.mapValuesTo(linkedMapOf()) { it.value.toList() })
    return LrcDocument(TimedTextDocument(withEndTimes(lines, metadata.lengthMs)), metadata)
}

private fun parseLyricLine(rawLine: String): List<TimedTextLine> {
    val line = rawLine.trimStart()
    val timestamps = ArrayList<Long>()
    var cursor = 0
    while (true) {
        val match = TIME_TAG.matchAt(line, cursor) ?: break
        timestamps += match.timeMillis()
        cursor = match.range.last + 1
    }
    if (timestamps.isEmpty()) return emptyList()

    val text = line.substring(cursor)
    return timestamps.map { TimedTextLine(beginMs = it, text = text) }
}

private fun withEndTimes(lines: List<TimedTextLine>, lastEndMs: Long?): List<TimedTextLine> =
    lines.mapIndexed { index, line ->
        line.copy(endMs = lines.getOrNull(index + 1)?.beginMs ?: lastEndMs)
    }

private fun MatchResult.timeMillis(): Long {
    val minutes = groupValues[1].toLong()
    val seconds = groupValues[2].toLong()
    val fraction = parseFraction(groupValues[3])
    return minutes * 60_000 + seconds * 1_000 + fraction
}

private fun parseFraction(digits: String): Long = when (digits.length) {
    0 -> 0L
    1 -> digits.toLong() * 100
    2 -> digits.toLong() * 10
    else -> digits.toLong()
}

private val LINE_BREAK = Regex("\\r\\n|\\r|\\n")
private val ID_TAG = Regex("\\[([A-Za-z][A-Za-z0-9_-]*):(.*)\\]")
private val TIME_TAG = Regex("\\[(\\d{1,5}):(\\d{1,2})(?:[.:](\\d{1,3}))?\\]")
private const val BOM = "﻿"
