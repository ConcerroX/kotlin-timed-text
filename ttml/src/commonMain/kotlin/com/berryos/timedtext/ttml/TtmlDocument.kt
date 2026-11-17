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
 * extensions are not interpreted. They remain available through [source] and
 * through the attribute bags on documents, lines and spans.
 *
 * Read-only: this module does not serialize TTML.
 */
public data class TtmlDocument(
    public val document: TimedTextDocument,
    public val language: String? = null,
    /** Original XML text, kept so unmodeled parts are not lost. */
    public val source: String = "",
    /** Unmodeled attributes on the `tt` root, keyed by qualified name. */
    public val rootAttributes: Map<String, String> = emptyMap(),
    /** W3C TTML1 metadata from `head/metadata`. */
    public val metadata: TtmlMetadata = TtmlMetadata(),
    /**
     * Apple `iTunesMetadata` translations keyed by line id (`itunes:key`).
     * Empty unless [TtmlParseOptions.appleExtensions] is enabled.
     */
    public val translations: Map<String, List<TtmlTextTrack>> = emptyMap(),
    /**
     * Apple `iTunesMetadata` transliterations keyed by line id (`itunes:key`).
     * Empty unless [TtmlParseOptions.appleExtensions] is enabled.
     */
    public val transliterations: Map<String, List<TtmlTextTrack>> = emptyMap(),
    /**
     * Apple `itunes:timing` value (`Word` or `Line`), when
     * [TtmlParseOptions.appleExtensions] is enabled.
     */
    public val timingMode: String? = null,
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
        public fun parse(text: String, options: TtmlParseOptions = TtmlParseOptions()): TtmlDocument =
            parseTtml(text, options)
    }
}

/** Thrown when TTML input cannot be parsed. */
public class TtmlParseException(message: String, cause: Throwable? = null) : Exception(message, cause)

/**
 * W3C TTML1 metadata from the `head/metadata` element.
 *
 * Repeated values keep their document order; only the first title, description
 * and copyright are exposed as single values.
 */
public data class TtmlMetadata(
    public val title: String? = null,
    public val description: String? = null,
    public val copyright: String? = null,
    public val agents: List<TtmlAgent> = emptyList(),
)

/** A `ttm:agent` declaration referenced by `ttm:agent` on content. */
public data class TtmlAgent(
    public val id: String,
    public val type: String? = null,
    public val names: List<String> = emptyList(),
)

/** One Apple translation or transliteration text linked to a line id. */
public data class TtmlTextTrack(
    public val language: String? = null,
    public val text: String,
)
