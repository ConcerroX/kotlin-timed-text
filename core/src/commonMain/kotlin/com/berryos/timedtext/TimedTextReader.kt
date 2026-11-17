package com.berryos.timedtext

/**
 * Detects and parses text using an explicit list of format parsers.
 *
 * Parsers are tried in order; the first [TimedTextParser.matches] wins. The
 * reader holds no global state, so callers decide which formats are available.
 */
public class TimedTextReader(
    private val parsers: List<TimedTextParser>,
) {
    public constructor(vararg parsers: TimedTextParser) : this(parsers.toList())

    public fun detect(text: String): TimedTextFormat? =
        parsers.firstOrNull { it.matches(text) }?.format

    public fun parse(text: String): TimedText? =
        parsers.firstOrNull { it.matches(text) }?.parse(text)
}
