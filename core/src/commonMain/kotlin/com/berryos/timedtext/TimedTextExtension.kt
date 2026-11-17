package com.berryos.timedtext

import kotlin.jvm.JvmInline

/**
 * Identifies a format extension detected in a timed text file.
 *
 * The type is open: format modules and third parties define their own values.
 */
@JvmInline
public value class TimedTextExtension(public val name: String) {
    public override fun toString(): String = name
}
