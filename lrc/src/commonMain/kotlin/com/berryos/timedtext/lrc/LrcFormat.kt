package com.berryos.timedtext.lrc

import com.berryos.timedtext.TimedText
import com.berryos.timedtext.TimedTextFormat
import com.berryos.timedtext.TimedTextParser

/** LRC format handler for [com.berryos.timedtext.TimedTextReader]. */
public object LrcFormat : TimedTextParser {
    public override val format: TimedTextFormat = TimedTextFormat("lrc")

    public override fun matches(text: String): Boolean =
        TIME_TAG.containsMatchIn(text) || ID_TAG.containsMatchIn(text)

    public override fun parse(text: String): TimedText? = LrcDocument.parse(text)

    /** Parses with explicit options. */
    public fun parse(text: String, options: LrcParseOptions): LrcDocument =
        LrcDocument.parse(text, options)
}

private val TIME_TAG = Regex("\\[\\d{1,5}:\\d{1,2}(?:[.:]\\d{1,3})?\\]")
private val ID_TAG = Regex("\\[[A-Za-z][A-Za-z0-9_-]*:")
