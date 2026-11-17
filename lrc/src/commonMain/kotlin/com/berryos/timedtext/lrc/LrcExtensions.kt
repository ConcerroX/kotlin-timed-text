package com.berryos.timedtext.lrc

import com.berryos.timedtext.TimedTextExtension

/** LRC format extensions. */
public object LrcExtensions {
    /** A2 inline `<mm:ss.xx>` word timestamps. */
    public val ENHANCED: TimedTextExtension = TimedTextExtension("lrc-enhanced")
}
