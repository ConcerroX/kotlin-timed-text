package com.berryos.timedtext.lrc

import com.berryos.timedtext.TimedText
import com.berryos.timedtext.TimedTextFormat
import com.berryos.timedtext.TimedTextParser

/** LRC format handler for [com.berryos.timedtext.TimedTextReader]. */
public object LrcFormat : TimedTextParser {
    public override val format: TimedTextFormat = TimedTextFormat("lrc")

    public override fun matches(text: String): Boolean =
        LRC_TIME_TAG.containsMatchIn(text) || LRC_ID_TAG.containsMatchIn(text)

    public override fun parse(text: String): TimedText? = parse(text, LrcParseOptions())

    /** Parses with explicit options. */
    public fun parse(text: String, options: LrcParseOptions): LrcDocument =
        LrcDocument.parse(text, options)
}
