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
}

/**
 * One timed line.
 *
 * [endMs] is the start of the next line when known; the final line uses the
 * duration declared by the source when available, otherwise it is null.
 */
public data class TimedTextLine(
    public val beginMs: Long,
    public val endMs: Long? = null,
    public val text: String,
)
