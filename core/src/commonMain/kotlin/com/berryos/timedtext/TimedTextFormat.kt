package com.berryos.timedtext

import kotlin.jvm.JvmInline

/**
 * Identifies a timed text format.
 *
 * The type is open: format modules and third parties define their own values.
 * Use a stable, namespaced identifier for formats outside this library.
 */
@JvmInline
public value class TimedTextFormat(public val name: String) {
    public override fun toString(): String = name
}
