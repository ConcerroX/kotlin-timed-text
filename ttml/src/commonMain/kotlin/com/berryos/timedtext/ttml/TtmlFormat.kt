package com.berryos.timedtext.ttml

import com.berryos.timedtext.TimedText
import com.berryos.timedtext.TimedTextFormat
import com.berryos.timedtext.TimedTextParser

/** TTML format handler for [com.berryos.timedtext.TimedTextReader]. */
public object TtmlFormat : TimedTextParser {
    public override val format: TimedTextFormat = TimedTextFormat("ttml")

    public override fun matches(text: String): Boolean {
        val trimmed = text.removePrefix(BOM).trimStart()
        return trimmed.startsWith("<") && TTML_ROOT.containsMatchIn(trimmed)
    }

    public override fun parse(text: String): TimedText? = TtmlDocument.parse(text)

    /** Parses with explicit options. */
    public fun parse(text: String, options: TtmlParseOptions): TtmlDocument =
        TtmlDocument.parse(text, options)
}

private const val BOM = "﻿"
private val TTML_ROOT = Regex("<tt(?:\\s|>)")
