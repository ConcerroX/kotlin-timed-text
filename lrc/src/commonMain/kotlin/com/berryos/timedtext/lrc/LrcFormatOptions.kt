package com.berryos.timedtext.lrc

/**
 * Options for [LrcDocument.toLrc].
 */
public data class LrcFormatOptions(
    /** Write spans as A2 inline `<mm:ss.xx>` word timestamps. */
    public val enhanced: Boolean = false,
)
