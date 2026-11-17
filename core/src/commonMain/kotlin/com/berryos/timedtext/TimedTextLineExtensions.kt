package com.berryos.timedtext

/**
 * Format-specific line extensions that do not belong to the neutral timed text
 * model.
 */
public data class TimedTextLineExtensions(
    /** Apple Music lyric extensions, when present. */
    public val apple: AppleLineExtensions? = null,
)
