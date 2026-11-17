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
