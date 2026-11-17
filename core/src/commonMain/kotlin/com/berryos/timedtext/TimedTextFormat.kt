package com.berryos.timedtext

import kotlin.jvm.JvmInline

/**
 * Identifies a timed text format.
 *
 * The type is open: format modules and third parties can define new identifiers.
 */
@JvmInline
public value class TimedTextFormat(public val name: String) {
    public companion object {
        public val LRC: TimedTextFormat = TimedTextFormat("lrc")
        public val TTML: TimedTextFormat = TimedTextFormat("ttml")
    }

    public override fun toString(): String = name
}
