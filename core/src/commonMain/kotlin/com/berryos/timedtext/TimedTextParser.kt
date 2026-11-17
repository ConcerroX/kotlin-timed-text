package com.berryos.timedtext

/** A format handler used by [TimedTextReader]. */
public interface TimedTextParser {
    public val format: TimedTextFormat

    /** Returns true when this parser recognizes the text. */
    public fun matches(text: String): Boolean

    /**
     * Parses with default options.
     *
     * Returns null when the parser cannot handle the text. Format-specific
     * options require calling the format module directly.
     */
    public fun parse(text: String): TimedText?
}
