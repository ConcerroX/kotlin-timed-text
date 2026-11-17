package com.berryos.timedtext.ttml

internal data class SpanContext(
    val beginMs: Long? = null,
    val endMs: Long? = null,
    val role: String? = null,
    val agentId: String? = null,
    val auxiliary: Boolean = false,
)
