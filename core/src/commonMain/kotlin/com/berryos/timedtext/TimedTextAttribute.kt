package com.berryos.timedtext

/**
 * Names an attribute without relying on a document-local XML prefix.
 *
 * [namespaceUri] is null for unqualified attributes.
 */
public data class TimedTextAttribute(
    public val namespaceUri: String?,
    public val localName: String,
) {
    public constructor(localName: String) : this(namespaceUri = null, localName = localName)
}

/** Looks up an attribute by namespace URI and local name. */
public operator fun Map<TimedTextAttribute, String>.get(
    namespaceUri: String?,
    localName: String,
): String? = this[TimedTextAttribute(namespaceUri, localName)]

/** Looks up an unqualified attribute. */
public operator fun Map<TimedTextAttribute, String>.get(localName: String): String? =
    this[TimedTextAttribute(localName)]
