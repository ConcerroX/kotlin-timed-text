package com.berryos.timedtext.ttml

import com.berryos.timedtext.TimedTextExtension

internal fun detectTtmlExtensions(text: String): Set<TimedTextExtension> {
    val extensions = linkedSetOf<TimedTextExtension>()
    if (APPLE_AUXILIARY_ROLE.containsMatchIn(text)) {
        extensions += TimedTextExtension.TTML_APPLE_AUXILIARY_TRACKS
    }
    if (text.contains(ITUNES_METADATA)) {
        extensions += TimedTextExtension.TTML_APPLE_SIDECAR_TRANSLATIONS
    }
    if (APPLE_TIMING_ATTRIBUTE.containsMatchIn(text)) {
        extensions += TimedTextExtension.TTML_APPLE_TIMING_MODE
    }
    if (APPLE_SONG_PART_ATTRIBUTE.containsMatchIn(text)) {
        extensions += TimedTextExtension.TTML_APPLE_SONG_PARTS
    }
    return extensions
}

private const val ITUNES_METADATA = "iTunesMetadata"
private val APPLE_AUXILIARY_ROLE = Regex("x-(?:translation|roman|bg)")
private val APPLE_TIMING_ATTRIBUTE = Regex("\\b[A-Za-z_][A-Za-z0-9_.-]*:timing\\s*=")
private val APPLE_SONG_PART_ATTRIBUTE = Regex("\\b[A-Za-z_][A-Za-z0-9_.-]*:(?:song-part|songPart)\\s*=")
