package com.berryos.timedtext.ttml

internal fun XmlElement.hasOwnTiming(context: ParseContext): Boolean =
    timeAttribute(ATTRIBUTE_BEGIN, context.timing) != null ||
        timeAttribute(ATTRIBUTE_END, context.timing) != null ||
        timeAttribute(ATTRIBUTE_DUR, context.timing) != null

internal fun XmlElement.hasSpanMetadata(): Boolean =
    ttmAttribute(ATTRIBUTE_ROLE) != null || ttmAttribute(ATTRIBUTE_AGENT) != null

internal fun XmlElement.resolveSpanContext(
    context: ParseContext,
    inherited: SpanContext,
    lineBeginMs: Long,
): SpanContext {
    val explicitBegin = timeAttribute(ATTRIBUTE_BEGIN, context.timing)
    val explicitEnd = timeAttribute(ATTRIBUTE_END, context.timing)
    val duration = timeAttribute(ATTRIBUTE_DUR, context.timing)
    val ownRole = ttmAttribute(ATTRIBUTE_ROLE)
    val ownAgent = ttmAttribute(ATTRIBUTE_AGENT)
    val role = ownRole ?: inherited.role
    val agentId = ownAgent ?: inherited.agentId
    val auxiliary = inherited.auxiliary || (context.appleExtensions && ownRole in APPLE_AUXILIARY_ROLES)
    val beginMs = explicitBegin ?: inherited.beginMs ?: lineBeginMs
    val endMs = explicitEnd ?: duration?.let { beginMs + it } ?: inherited.endMs
    return SpanContext(
        beginMs = beginMs,
        endMs = endMs,
        role = role,
        agentId = agentId,
        auxiliary = auxiliary,
    )
}

private val APPLE_AUXILIARY_ROLES = setOf("x-translation", "x-roman", "x-bg")

private const val ATTRIBUTE_BEGIN = "begin"
private const val ATTRIBUTE_END = "end"
private const val ATTRIBUTE_DUR = "dur"
private const val ATTRIBUTE_ROLE = "role"
private const val ATTRIBUTE_AGENT = "agent"
