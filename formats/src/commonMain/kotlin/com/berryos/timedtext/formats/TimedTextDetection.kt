package com.berryos.timedtext.formats

import com.berryos.timedtext.TimedText
import com.berryos.timedtext.TimedTextFormat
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
        TimedTextFormat.LRC -> LrcDocument.parse(text, options.lrc)
        TimedTextFormat.TTML -> TtmlDocument.parse(text, options.ttml)
        else -> null
    }

private const val BOM = "﻿"

private val TTML_ROOT = Regex("<tt(?:\\s|>)")
private val LRC_TIME_TAG = Regex("\\[\\d{1,5}:\\d{1,2}(?:[.:]\\d{1,3})?\\]")
private val LRC_ID_TAG = Regex("\\[[A-Za-z][A-Za-z0-9_-]*:")
