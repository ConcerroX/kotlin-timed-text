package com.berryos.timedtext.ttml

import com.berryos.timedtext.TimedTextSpan
import com.berryos.timedtext.TimedTextSpanExtension

/** TTML span data that does not belong to the neutral model. */
public data class TtmlSpanExtension(
    /** `ttm:role` value. */
    public val role: String? = null,
    /** `ttm:agent` value. */
    public val agentId: String? = null,
) : TimedTextSpanExtension

/** Returns the TTML span extension, if any. */
public val TimedTextSpan.ttml: TtmlSpanExtension?
    get() = extensions.filterIsInstance<TtmlSpanExtension>().firstOrNull()
