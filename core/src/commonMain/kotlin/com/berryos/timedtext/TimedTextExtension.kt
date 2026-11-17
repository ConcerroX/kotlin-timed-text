package com.berryos.timedtext

import kotlin.jvm.JvmInline

/**
 * Identifies a format extension detected in a timed text file.
 *
 * The type is open: format modules and third parties can define new identifiers.
 */
@JvmInline
public value class TimedTextExtension(public val name: String) {
    public companion object {
        public val LRC_ENHANCED: TimedTextExtension = TimedTextExtension("lrc-enhanced")
        public val TTML_APPLE_AUXILIARY_TRACKS: TimedTextExtension =
            TimedTextExtension("ttml-apple-auxiliary-tracks")
        public val TTML_APPLE_SIDECAR_TRANSLATIONS: TimedTextExtension =
            TimedTextExtension("ttml-apple-sidecar-translations")
        public val TTML_APPLE_TIMING_MODE: TimedTextExtension = TimedTextExtension("ttml-apple-timing-mode")
        public val TTML_APPLE_SONG_PARTS: TimedTextExtension = TimedTextExtension("ttml-apple-song-parts")
    }

    public override fun toString(): String = name
}
