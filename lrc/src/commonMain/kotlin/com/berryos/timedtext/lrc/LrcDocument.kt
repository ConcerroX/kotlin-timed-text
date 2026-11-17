package com.berryos.timedtext.lrc

import com.berryos.timedtext.TimedText
import com.berryos.timedtext.TimedTextDocument
import com.berryos.timedtext.TimedTextExtension
import com.berryos.timedtext.TimedTextFormat
import com.berryos.timedtext.TimedTextLine
import com.berryos.timedtext.TimedTextSpan

/**
 * An LRC file: ID tags plus a timed text document.
 *
 * Standard LRC parsing is always enabled: ID tags, `[mm:ss.xx]` timestamps,
 * multiple timestamps on one line, and the `offset` tag. Enhanced LRC (LRC A2)
 * word timing is opt-in through [parse] and [toLrc]. Playback time is always in
 * milliseconds.
 */
public data class LrcDocument(
    public override val document: TimedTextDocument,
    public val metadata: LrcMetadata = LrcMetadata(),
    public override val extensions: Set<TimedTextExtension> = emptySet(),
) : TimedText {
    /** Timed lines, sorted by [TimedTextLine.beginMs]. */
    public override val lines: List<TimedTextLine> get() = document.lines

    public override val format: TimedTextFormat get() = TimedTextFormat.LRC

    /** Overall timestamp adjustment from the `offset` tag. */
    public val offsetMs: Long get() = metadata.offsetMs

    /**
     * Returns the line visible at [timeMs].
     *
     * A positive [offsetMs] makes lyrics appear sooner, so it is added to the
     * playback time before the lookup.
     */
    public override fun lineAt(timeMs: Long): TimedTextLine? = document.lineAt(timeMs + offsetMs)

    /**
     * Returns the timed span visible at [timeMs], or null when the active line
     * has no word-level timing.
     */
    public override fun spanAt(timeMs: Long): TimedTextSpan? = document.spanAt(timeMs + offsetMs)

    /**
     * Serializes this document back to LRC text.
     *
     * When [LrcFormatOptions.enhanced] is true and a line has word timing, the
     * spans are written as inline `<mm:ss.xx>` markers. Otherwise the spans are
     * dropped and only the plain line text is written.
     */
    public fun toLrc(options: LrcFormatOptions = LrcFormatOptions()): String = formatLrc(this, options)

    public companion object {
        /**
         * Parses LRC text. Lines without a timestamp are ignored in the default
         * lenient mode.
         *
         * When [LrcParseOptions.enhanced] is true, inline `<mm:ss.xx>` word
         * timestamps are parsed as [com.berryos.timedtext.TimedTextSpan]s. By
         * default the enhanced syntax is disabled and those markers remain part
         * of the line text.
         */
        public fun parse(text: String, options: LrcParseOptions = LrcParseOptions()): LrcDocument =
            parseLrc(text, options)
    }
}
