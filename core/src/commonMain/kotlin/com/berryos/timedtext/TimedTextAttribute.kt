package com.berryos.timedtext

/**
 * Names an attribute without relying on a document-local XML prefix.
 *
 * Unqualified attributes use an empty [namespaceUri].
 */
public data class TimedTextAttribute(
    public val namespaceUri: String,
    public val localName: String,
)

/** Looks up an attribute by namespace URI and local name. */
public operator fun Map<TimedTextAttribute, String>.get(
    namespaceUri: String,
    localName: String,
): String? = this[TimedTextAttribute(namespaceUri, localName)]
