package com.berryos.timedtext.lrc

import com.berryos.timedtext.TimedTextDocument
import com.berryos.timedtext.TimedTextLine

/**
 * An LRC file: ID tags plus a timed text document.
 *
 * Parsing supports the standard LRC form: ID tags, `[mm:ss.xx]` timestamps,
 * multiple timestamps on one line, and the `offset` tag. Playback time is
 * always in milliseconds.
 */
public data class LrcDocument(
    public val document: TimedTextDocument,
    public val metadata: LrcMetadata = LrcMetadata(),
) {
    /** Timed lines, sorted by [TimedTextLine.beginMs]. */
    public val lines: List<TimedTextLine> get() = document.lines

    /** Overall timestamp adjustment from the `offset` tag. */
    public val offsetMs: Long get() = metadata.offsetMs

    /**
     * Returns the line visible at [timeMs].
     *
     * A positive [offsetMs] makes lyrics appear sooner, so it is added to the
     * playback time before the lookup.
     */
    public fun lineAt(timeMs: Long): TimedTextLine? = document.lineAt(timeMs + offsetMs)

    /** Serializes this document back to standard LRC text. */
    public fun toLrc(): String = formatLrc(this)

    public companion object {

        /** Parses standard LRC text. Lines without a timestamp are ignored. */
        public fun parse(text: String): LrcDocument = parseLrc(text)
    }
}
