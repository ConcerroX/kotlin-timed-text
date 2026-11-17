package com.berryos.timedtext.lrc

import com.berryos.timedtext.TimedTextDocument
import com.berryos.timedtext.TimedTextLine
import com.berryos.timedtext.TimedTextSpan

internal fun parseLrc(text: String, options: LrcParseOptions): LrcDocument {
    val tags = linkedMapOf<String, MutableList<String>>()
    val lines = ArrayList<TimedTextLine>()
    var enhancedMarkers = false

    text.removePrefix(BOM).split(LINE_BREAK).forEachIndexed { index, rawLine ->
        val line = rawLine.trimEnd('\r')
        val idTag = ID_TAG.matchEntire(line.trim())
        if (idTag != null) {
            val key = idTag.groupValues[1].lowercase()
            tags.getOrPut(key) { mutableListOf() } += idTag.groupValues[2]
            return@forEachIndexed
        }
        val parsed = parseLyricLine(line, options.enhanced)
        if (parsed.lines.isEmpty() && options.strict && line.isNotBlank()) {
            throw LrcParseException(index + 1, line)
        }
        enhancedMarkers = enhancedMarkers || parsed.hasWordMarkers
        lines += parsed.lines
    }

    lines.sortBy(TimedTextLine::beginMs)
    val metadata = LrcMetadata(tags.mapValuesTo(linkedMapOf()) { it.value.toList() })
    return LrcDocument(
        document = TimedTextDocument(withEndTimes(lines, metadata.lengthMs)),
        metadata = metadata,
        extensions = if (enhancedMarkers) setOf(LrcExtensions.ENHANCED) else emptySet(),
    )
}

private class ParsedLyricLine(
    val lines: List<TimedTextLine>,
    val hasWordMarkers: Boolean,
)

private fun parseLyricLine(rawLine: String, enhanced: Boolean): ParsedLyricLine {
    val line = rawLine.trimStart()
    val timestamps = ArrayList<Long>()
    var cursor = 0
    while (true) {
        val match = TIME_TAG.matchAt(line, cursor) ?: break
        timestamps += match.timeMillis()
        cursor = match.range.last + 1
    }
    if (timestamps.isEmpty()) return ParsedLyricLine(emptyList(), hasWordMarkers = false)

    val content = line.substring(cursor)
    val hasWordMarkers = WORD_TAG.containsMatchIn(content)
    val (text, spans) = if (enhanced) parseSpans(content) else content to emptyList()
    return ParsedLyricLine(
        lines = timestamps.map { TimedTextLine(beginMs = it, text = text, spans = spans) },
        hasWordMarkers = hasWordMarkers,
    )
}

private fun parseSpans(content: String): Pair<String, List<TimedTextSpan>> {
    if (!content.contains(WORD_TAG_OPEN)) return content to emptyList()

    val text = StringBuilder()
    val spans = ArrayList<TimedTextSpan>()
    var cursor = 0
    var spanBegin: Long? = null
    var spanTextStart = 0

    for (match in WORD_TAG.findAll(content)) {
        text.append(content.substring(cursor, match.range.first))
        if (spanBegin != null) {
            spans += TimedTextSpan(
                beginMs = spanBegin,
                text = content.substring(spanTextStart, match.range.first),
            )
        }
        spanBegin = match.timeMillis()
        spanTextStart = match.range.last + 1
        cursor = match.range.last + 1
    }

    text.append(content.substring(cursor))
    if (spanBegin != null) {
        spans += TimedTextSpan(beginMs = spanBegin, text = content.substring(spanTextStart))
    }
    return text.toString() to spans
}

private fun withEndTimes(lines: List<TimedTextLine>, lastEndMs: Long?): List<TimedTextLine> =
    lines.mapIndexed { index, line ->
        val endMs = lines.getOrNull(index + 1)?.beginMs ?: lastEndMs
        line.copy(endMs = endMs, spans = withSpanEnds(line.spans, endMs))
    }

private fun withSpanEnds(spans: List<TimedTextSpan>, lineEndMs: Long?): List<TimedTextSpan> =
    spans.mapIndexed { index, span ->
        span.copy(endMs = spans.getOrNull(index + 1)?.beginMs ?: lineEndMs)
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
private val WORD_TAG = Regex("<(\\d{1,5}):(\\d{1,2})(?:[.:](\\d{1,3}))?>")
private const val WORD_TAG_OPEN = '<'
private const val BOM = "﻿"
