package com.berryos.timedtext.formats

import com.berryos.timedtext.TimedText
import com.berryos.timedtext.TimedTextFormat

/**
 * Detection facade over the format modules.
 *
 * The base [TimedText] type is open; this object only knows the formats shipped
 * with the library.
 */
public object TimedTextFormats {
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
