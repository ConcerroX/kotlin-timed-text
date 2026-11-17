package com.berryos.timedtext.formats

import com.berryos.timedtext.lrc.LrcDocument
import com.berryos.timedtext.ttml.TtmlDocument

internal fun detectFormat(text: String): TimedTextFormat? {
    val trimmed = text.removePrefix(BOM).trimStart()
    if (trimmed.startsWith("<")) {
        return if (TTML_ROOT.containsMatchIn(trimmed)) TimedTextFormat.TTML else null
    }
    return if (LRC_TIME_TAG.containsMatchIn(text) || LRC_ID_TAG.containsMatchIn(text)) {
        TimedTextFormat.LRC
    } else {
        null
    }
}

internal fun parseTimedText(text: String, options: TimedTextParseOptions): TimedText? =
    when (detectFormat(text)) {
        TimedTextFormat.LRC -> LrcTimedText(
            lrc = LrcDocument.parse(text, options.lrc),
            extensions = detectLrcExtensions(text),
        )
        TimedTextFormat.TTML -> TtmlTimedText(
            ttml = TtmlDocument.parse(text, options.ttml),
            extensions = detectTtmlExtensions(text),
        )
        null -> null
    }

internal fun detectLrcExtensions(text: String): Set<TimedTextExtension> {
    val extensions = linkedSetOf<TimedTextExtension>()
    if (LRC_WORD_MARKER.containsMatchIn(text)) extensions += TimedTextExtension.LRC_ENHANCED
    return extensions
}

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

private const val BOM = "﻿"
private const val ITUNES_METADATA = "iTunesMetadata"

private val TTML_ROOT = Regex("<tt(?:\\s|>)")
private val LRC_TIME_TAG = Regex("\\[\\d{1,5}:\\d{1,2}(?:[.:]\\d{1,3})?\\]")
private val LRC_ID_TAG = Regex("\\[[A-Za-z][A-Za-z0-9_-]*:")
private val LRC_WORD_MARKER = Regex("<\\d{1,5}:\\d{1,2}(?:[.:]\\d{1,3})?>")
private val APPLE_AUXILIARY_ROLE = Regex("x-(?:translation|roman|bg)")
private val APPLE_TIMING_ATTRIBUTE = Regex("\\b[A-Za-z_][A-Za-z0-9_.-]*:timing\\s*=")
private val APPLE_SONG_PART_ATTRIBUTE = Regex("\\b[A-Za-z_][A-Za-z0-9_.-]*:(?:song-part|songPart)\\s*=")
