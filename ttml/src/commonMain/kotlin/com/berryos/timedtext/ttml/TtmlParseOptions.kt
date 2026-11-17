package com.berryos.timedtext.ttml

/**
 * Options for [TtmlDocument.parse].
 */
public data class TtmlParseOptions(
    /**
     * Treat Apple Music auxiliary tracks as non-lyric content.
     *
     * When true, spans whose `ttm:role` is `x-translation`, `x-roman` or `x-bg`
     * are kept as spans with their role and attributes, but their text is not
     * appended to the main line text. This keeps translations, romanizations and
     * background vocals out of the primary lyrics.
     *
     * Defaults to false, which preserves the plain TTML behavior of including
     * their text in the line.
     */
    public val appleExtensions: Boolean = false,
)
