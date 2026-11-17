package com.berryos.timedtext.lrc

/**
 * Options for [LrcDocument.parse].
 */
public data class LrcParseOptions(
    /**
     * Parse A2 inline `<mm:ss.xx>` word timestamps. When false, those markers
     * remain part of the line text.
     */
    public val enhanced: Boolean = false,
    /**
     * Throw [LrcParseException] for non-empty lines that contain neither an ID
     * tag nor a timestamp. Defaults to false, which ignores such lines.
     */
    public val strict: Boolean = false,
)
