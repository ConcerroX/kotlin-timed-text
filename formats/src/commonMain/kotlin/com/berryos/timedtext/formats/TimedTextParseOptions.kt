package com.berryos.timedtext.formats

import com.berryos.timedtext.lrc.LrcParseOptions
import com.berryos.timedtext.ttml.TtmlParseOptions

/** Options for [TimedTextFormats.parse]. */
public data class TimedTextParseOptions(
    public val lrc: LrcParseOptions = LrcParseOptions(),
    public val ttml: TtmlParseOptions = TtmlParseOptions(),
)
