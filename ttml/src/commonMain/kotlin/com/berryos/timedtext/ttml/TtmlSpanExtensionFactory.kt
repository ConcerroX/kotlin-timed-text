package com.berryos.timedtext.ttml

import com.berryos.timedtext.TimedTextSpanExtension

internal fun ttmlSpanExtensions(role: String?, agentId: String?): List<TimedTextSpanExtension> =
    if (role == null && agentId == null) emptyList() else listOf(TtmlSpanExtension(role, agentId))
