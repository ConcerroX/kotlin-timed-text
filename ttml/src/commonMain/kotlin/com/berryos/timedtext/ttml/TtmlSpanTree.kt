package com.berryos.timedtext.ttml

internal fun XmlElement.hasStructuredDescendant(context: ParseContext): Boolean =
    children.filterIsInstance<XmlElement>().any { child ->
        (child.localName == ELEMENT_SPAN && child.isStructured(context)) ||
            child.hasStructuredDescendant(context)
    }

private fun XmlElement.isStructured(context: ParseContext): Boolean =
    timeAttribute(ATTRIBUTE_BEGIN, context.timing) != null ||
        timeAttribute(ATTRIBUTE_END, context.timing) != null ||
        timeAttribute(ATTRIBUTE_DUR, context.timing) != null ||
        ttmAttribute(ATTRIBUTE_ROLE) != null ||
        ttmAttribute(ATTRIBUTE_AGENT) != null

private const val ELEMENT_SPAN = "span"
private const val ATTRIBUTE_BEGIN = "begin"
private const val ATTRIBUTE_END = "end"
private const val ATTRIBUTE_DUR = "dur"
private const val ATTRIBUTE_ROLE = "role"
private const val ATTRIBUTE_AGENT = "agent"
