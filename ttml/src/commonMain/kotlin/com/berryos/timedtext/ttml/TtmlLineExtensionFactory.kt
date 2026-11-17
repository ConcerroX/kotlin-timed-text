package com.berryos.timedtext.ttml

import com.berryos.timedtext.TimedTextLineExtension

internal fun ttmlLineExtensions(
    role: String?,
    agentId: String?,
    songPart: String?,
): List<TimedTextLineExtension> =
    if (role == null && agentId == null && songPart == null) {
        emptyList()
    } else {
        listOf(TtmlLineExtension(role = role, agentId = agentId, songPart = songPart))
    }
