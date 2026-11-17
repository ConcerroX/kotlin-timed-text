package com.berryos.timedtext.ttml

import com.berryos.timedtext.TimedTextLine
import com.berryos.timedtext.TimedTextLineExtension

/** TTML line data that does not belong to the neutral model. */
public data class TtmlLineExtension(
    /** `ttm:role` value. */
    public val role: String? = null,
    /** `ttm:agent` value. */
    public val agentId: String? = null,
    /** Apple `itunes:song-part` value inherited from an ancestor. */
    public val songPart: String? = null,
) : TimedTextLineExtension {
    internal companion object {
        fun of(role: String?, agentId: String?, songPart: String?): List<TimedTextLineExtension> =
            if (role == null && agentId == null && songPart == null) {
                emptyList()
            } else {
                listOf(TtmlLineExtension(role = role, agentId = agentId, songPart = songPart))
            }
    }
}

/** Returns the TTML line extension, if any. */
public val TimedTextLine.ttml: TtmlLineExtension?
    get() = extensions.filterIsInstance<TtmlLineExtension>().firstOrNull()
