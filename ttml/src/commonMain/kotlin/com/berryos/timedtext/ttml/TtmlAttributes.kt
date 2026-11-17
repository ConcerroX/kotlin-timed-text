package com.berryos.timedtext.ttml

internal fun XmlAttribute.isTtmlMetadataAttribute(): Boolean =
    (localName == ATTRIBUTE_ROLE || localName == ATTRIBUTE_AGENT) &&
        (namespaceUri == TTM_NAMESPACE || namespaceUri.isEmpty())

internal fun XmlAttribute.isIdentifierAttribute(): Boolean =
    (localName == ID && (namespaceUri == XML_NAMESPACE || namespaceUri.isEmpty())) ||
        (localName == ATTRIBUTE_ITUNES_KEY && namespaceUri == ITUNES_NAMESPACE)

private const val ATTRIBUTE_ROLE = "role"
private const val ATTRIBUTE_AGENT = "agent"
private const val ATTRIBUTE_ITUNES_KEY = "key"
