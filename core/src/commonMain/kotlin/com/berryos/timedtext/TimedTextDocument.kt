package com.berryos.timedtext

/**
 * A format-neutral collection of timed lines, sorted by [TimedTextLine.beginMs].
 */
public data class TimedTextDocument(
    public val lines: List<TimedTextLine>,
) {
    /**
     * Returns the last line whose [TimedTextLine.beginMs] is at or before [timeMs],
     * or null when no line has started yet.
     *
     * Lines must be sorted by [TimedTextLine.beginMs]; the parsers in this library
     * always return sorted documents.
     */
    public fun lineAt(timeMs: Long): TimedTextLine? {
        var low = 0
        var high = lines.lastIndex
        var found = -1
        while (low <= high) {
            val middle = (low + high) ushr 1
            if (lines[middle].beginMs <= timeMs) {
                found = middle
                low = middle + 1
            } else {
                high = middle - 1
            }
        }
        return if (found >= 0) lines[found] else null
    }

    /**
     * Returns the timed span visible at [timeMs], or null when the active line
     * has no word-level timing or no line has started yet.
     */
    public fun spanAt(timeMs: Long): TimedTextSpan? = lineAt(timeMs)?.spanAt(timeMs)

    /**
     * Returns a copy with lines sorted by start time and their spans normalized.
     *
     * Parsers already return normalized documents. Use this when constructing a
     * document manually so [lineAt] and [spanAt] can perform binary search.
     */
    public fun normalized(): TimedTextDocument =
        copy(lines = lines.sortedBy { it.beginMs }.map { it.normalized() })
}

/**
 * One timed line.
 *
 * [endMs] is the start of the next line when known; the final line uses the
 * duration declared by the source when available, otherwise it is null.
 *
 * [spans] hold word or syllable timing when the source provides it. A prefix
 * without a marker of its own is not represented by a span and is considered
 * timed from [beginMs].
 *
 * [language] is a BCP-47 tag inherited from the source document, when present.
 *
 * [attributes] holds format-specific attributes that are not otherwise modeled,
 * keyed by their qualified name. LRC leaves this empty.
 *
 * [role] and [agentId] carry the TTML `ttm:role` and `ttm:agent` values when
 * present. Other formats leave them null.
 *
 * [id] is the source identifier, such as a TTML `xml:id` or `itunes:key`.
 *
 * [extensions] carries format-specific line data. Apple `itunes:song-part`
 * appears under [TimedTextLineExtensions.apple].
 */
public data class TimedTextLine(
    public val beginMs: Long,
    public val endMs: Long? = null,
    public val text: String,
    public val spans: List<TimedTextSpan> = emptyList(),
    public val language: String? = null,
    public val attributes: Map<String, String> = emptyMap(),
    public val role: String? = null,
    public val agentId: String? = null,
    public val id: String? = null,
    public val extensions: TimedTextLineExtensions = TimedTextLineExtensions(),
) {
    /**
     * Returns the last span whose [TimedTextSpan.beginMs] is at or before [timeMs],
     * or null when there is no span timing.
     *
     * Spans must be sorted by [TimedTextSpan.beginMs].
     */
    public fun spanAt(timeMs: Long): TimedTextSpan? {
        var low = 0
        var high = spans.lastIndex
        var found = -1
        while (low <= high) {
            val middle = (low + high) ushr 1
            if (spans[middle].beginMs <= timeMs) {
                found = middle
                low = middle + 1
            } else {
                high = middle - 1
            }
        }
        return if (found >= 0) spans[found] else null
    }

    /**
     * Returns a copy with sorted spans, clamped ends and span intervals kept
     * inside this line when [endMs] is known.
     */
    public fun normalized(): TimedTextLine {
        val lineEnd = endMs?.coerceAtLeast(beginMs)
        val normalizedSpans = spans.sortedBy { it.beginMs }.map { span ->
            val spanBegin = lineEnd
                ?.let { span.beginMs.coerceIn(beginMs, it) }
                ?: span.beginMs.coerceAtLeast(beginMs)
            val spanEnd = span.endMs?.let { end ->
                val bounded = end.coerceAtLeast(spanBegin)
                lineEnd?.let { bounded.coerceAtMost(it) } ?: bounded
            }
            span.copy(beginMs = spanBegin, endMs = spanEnd)
        }
        return copy(endMs = lineEnd, spans = normalizedSpans)
    }
}

/**
 * A word or syllable with its own start time.
 *
 * The span text includes the whitespace displayed with it, so joining all spans
 * reproduces the timed part of [TimedTextLine.text].
 *
 * [attributes] holds format-specific attributes that are not otherwise modeled,
 * keyed by their qualified name. LRC leaves this empty.
 *
 * [role] and [agentId] carry the TTML `ttm:role` and `ttm:agent` values when
 * present. Other formats leave them null.
 */
public data class TimedTextSpan(
    public val beginMs: Long,
    public val endMs: Long? = null,
    public val text: String,
    public val attributes: Map<String, String> = emptyMap(),
    public val role: String? = null,
    public val agentId: String? = null,
)
