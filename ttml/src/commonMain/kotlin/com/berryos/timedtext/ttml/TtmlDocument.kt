package com.berryos.timedtext.ttml

import com.berryos.timedtext.TimedTextDocument
import com.berryos.timedtext.TimedTextLine
import com.berryos.timedtext.TimedTextSpan

/**
 * A TTML document parsed into the shared timed text model.
 *
 * The parser covers the W3C TTML core structure used for lyrics: `tt`, `head`,
 * `body`, `div`, `p`, `span` and `br`, with `begin`, `end` and `dur` timing in
 * clock-time or offset-time form and `xml:lang` inheritance.
 *
 * Styling, regions, layout, profiles, animations and application-specific
 * extensions are ignored. Read-only: this module does not serialize TTML.
 */
public data class TtmlDocument(
    public val document: TimedTextDocument,
    public val language: String? = null,
) {
    /** Timed lines, sorted by [TimedTextLine.beginMs]. */
    public val lines: List<TimedTextLine> get() = document.lines

    /** Returns the line visible at [timeMs], or null when no line has started. */
    public fun lineAt(timeMs: Long): TimedTextLine? = document.lineAt(timeMs)

    /** Returns the timed span visible at [timeMs], or null when there is none. */
    public fun spanAt(timeMs: Long): TimedTextSpan? = document.spanAt(timeMs)

    public companion object {
        /**
         * Parses W3C TTML text.
         *
         * Throws [TtmlParseException] when the input is not well-formed XML or
         * does not have a `tt` root element.
         */
        public fun parse(text: String): TtmlDocument = parseTtml(text)
    }
}

/** Thrown when TTML input cannot be parsed. */
public class TtmlParseException(message: String, cause: Throwable? = null) : Exception(message, cause)
