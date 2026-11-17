package com.berryos.timedtext.formats

import com.berryos.timedtext.TimedTextDocument
import com.berryos.timedtext.TimedTextLine
import com.berryos.timedtext.TimedTextSpan
import com.berryos.timedtext.lrc.LrcDocument
import com.berryos.timedtext.ttml.TtmlDocument

/**
 * A parsed timed text file.
 *
 * The concrete type identifies the source format, and [extensions] reports the
 * format extensions detected in the file.
 */
public sealed interface TimedText {
    public val format: TimedTextFormat
    public val extensions: Set<TimedTextExtension>
    public val document: TimedTextDocument
    public val lines: List<TimedTextLine> get() = document.lines

    public fun lineAt(timeMs: Long): TimedTextLine? = document.lineAt(timeMs)

    public fun spanAt(timeMs: Long): TimedTextSpan? = document.spanAt(timeMs)

    public companion object {
        /** Detects the format without parsing. Returns null when unrecognized. */
        public fun detect(text: String): TimedTextFormat? = detectFormat(text)

        /**
         * Detects and parses LRC or TTML text.
         *
         * Returns null when the text does not look like either format. Malformed
         * TTML throws [com.berryos.timedtext.ttml.TtmlParseException].
         */
        public fun parse(
            text: String,
            options: TimedTextParseOptions = TimedTextParseOptions(),
        ): TimedText? = parseTimedText(text, options)
    }
}

/** A parsed LRC file. */
public data class LrcTimedText(
    public val lrc: LrcDocument,
    public override val extensions: Set<TimedTextExtension> = emptySet(),
) : TimedText {
    public override val format: TimedTextFormat get() = TimedTextFormat.LRC
    public override val document: TimedTextDocument get() = lrc.document
}

/** A parsed TTML file. */
public data class TtmlTimedText(
    public val ttml: TtmlDocument,
    public override val extensions: Set<TimedTextExtension> = emptySet(),
) : TimedText {
    public override val format: TimedTextFormat get() = TimedTextFormat.TTML
    public override val document: TimedTextDocument get() = ttml.document
}
