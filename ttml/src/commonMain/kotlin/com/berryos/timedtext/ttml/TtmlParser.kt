package com.berryos.timedtext.ttml

import com.berryos.timedtext.TimedTextDocument
import com.berryos.timedtext.TimedTextLine
import com.berryos.timedtext.TimedTextSpan

internal fun parseTtml(text: String, options: TtmlParseOptions): TtmlDocument {
    val root = readTree(text) ?: throw TtmlParseException("No root element")
    if (root.localName != ELEMENT_TT) {
        throw TtmlParseException("Not a TTML document: missing tt root")
    }

    val language = root.xmlLanguage()
    val drafts = ArrayList<LineDraft>()
    root.collectLines(language, 0L, null, options.appleExtensions, drafts)
    val sidecar = if (options.appleExtensions) parseAppleSidecar(root) else AppleSidecar(emptyMap(), emptyMap())

    return TtmlDocument(
        document = TimedTextDocument(resolveLines(drafts)),
        language = language,
        source = text,
        rootAttributes = root.sourceAttributes(excludeLanguage = true),
        metadata = parseMetadata(root),
        translations = sidecar.translations,
        transliterations = sidecar.transliterations,
    )
}

private fun XmlElement.collectLines(
    inheritedLanguage: String?,
    inheritedBeginMs: Long,
    inheritedEndMs: Long?,
    appleExtensions: Boolean,
    output: MutableList<LineDraft>,
) {
    val language = xmlLanguage() ?: inheritedLanguage
    val beginMs = timeAttribute(ATTRIBUTE_BEGIN) ?: inheritedBeginMs
    val endMs = timeAttribute(ATTRIBUTE_END)
        ?: timeAttribute(ATTRIBUTE_DUR)?.let { beginMs + it }
        ?: inheritedEndMs

    if (localName == ELEMENT_P) {
        output += buildLine(beginMs, endMs, language, appleExtensions)
    }

    children.filterIsInstance<XmlElement>().forEach { child ->
        child.collectLines(language, beginMs, endMs, appleExtensions, output)
    }
}

private fun XmlElement.buildLine(
    beginMs: Long,
    endMs: Long?,
    language: String?,
    appleExtensions: Boolean,
): LineDraft {
    val text = StringBuilder()
    val spans = ArrayList<TimedTextSpan>()
    appendContent(text, spans, beginMs, appleExtensions)
    return LineDraft(
        beginMs = beginMs,
        endMs = endMs,
        text = text.toString(),
        spans = spans,
        language = language,
        role = ttmAttribute(ATTRIBUTE_ROLE),
        agentId = ttmAttribute(ATTRIBUTE_AGENT),
        id = itunesAttribute(ATTRIBUTE_ITUNES_KEY) ?: xmlId(),
        attributes = sourceAttributes(excludeLanguage = true, excludeIdentifiers = true),
    )
}

private fun XmlElement.appendContent(
    text: StringBuilder,
    spans: MutableList<TimedTextSpan>,
    lineBeginMs: Long,
    appleExtensions: Boolean,
) {
    children.forEach { child ->
        when (child) {
            is XmlText -> text.append(child.value)
            is XmlElement -> child.appendElement(text, spans, lineBeginMs, appleExtensions)
        }
    }
}

private fun XmlElement.appendElement(
    text: StringBuilder,
    spans: MutableList<TimedTextSpan>,
    lineBeginMs: Long,
    appleExtensions: Boolean,
) {
    when (localName) {
        ELEMENT_BR -> text.append('\n')
        ELEMENT_SPAN -> appendSpan(text, spans, lineBeginMs, appleExtensions)
        else -> appendContent(text, spans, lineBeginMs, appleExtensions)
    }
}

private fun XmlElement.appendSpan(
    text: StringBuilder,
    spans: MutableList<TimedTextSpan>,
    lineBeginMs: Long,
    appleExtensions: Boolean,
) {
    val explicitBegin = timeAttribute(ATTRIBUTE_BEGIN)
    val explicitEnd = timeAttribute(ATTRIBUTE_END)
    val duration = timeAttribute(ATTRIBUTE_DUR)
    val role = ttmAttribute(ATTRIBUTE_ROLE)
    val agentId = ttmAttribute(ATTRIBUTE_AGENT)
    val hasTiming = explicitBegin != null || explicitEnd != null || duration != null
    if (!hasTiming && role == null && agentId == null) {
        appendContent(text, spans, lineBeginMs, appleExtensions)
        return
    }

    val spanBegin = explicitBegin ?: lineBeginMs
    val spanEnd = explicitEnd ?: duration?.let { spanBegin + it }
    val content = textContent()
    if (!appleExtensions || role !in APPLE_AUXILIARY_ROLES) {
        text.append(content)
    }
    spans += TimedTextSpan(
        beginMs = spanBegin,
        endMs = spanEnd,
        text = content,
        attributes = sourceAttributes(excludeLanguage = false),
        role = role,
        agentId = agentId,
    )
}

private fun resolveLines(drafts: List<LineDraft>): List<TimedTextLine> {
    val sorted = drafts.sortedBy { it.beginMs }
    return sorted.mapIndexed { index, draft ->
        val endMs = draft.endMs ?: sorted.getOrNull(index + 1)?.beginMs
        val spans = draft.spans.mapIndexed { spanIndex, span ->
            span.copy(endMs = span.endMs ?: draft.spans.getOrNull(spanIndex + 1)?.beginMs ?: endMs)
        }
        TimedTextLine(
            beginMs = draft.beginMs,
            endMs = endMs,
            text = draft.text,
            spans = spans,
            language = draft.language,
            attributes = draft.attributes,
            role = draft.role,
            agentId = draft.agentId,
            id = draft.id,
        )
    }
}

private fun XmlElement.sourceAttributes(
    excludeLanguage: Boolean,
    excludeIdentifiers: Boolean = false,
): Map<String, String> =
    attributes.filterNot { attribute ->
        attribute.localName in TIMING_ATTRIBUTES ||
            attribute.isTtmlMetadataAttribute() ||
            (excludeLanguage && attribute.isXmlLanguage()) ||
            (excludeIdentifiers && attribute.isIdentifierAttribute())
    }.associate { it.qualifiedName to it.value }

private fun XmlAttribute.isTtmlMetadataAttribute(): Boolean =
    (localName == ATTRIBUTE_ROLE || localName == ATTRIBUTE_AGENT) &&
        (namespaceUri == TTM_NAMESPACE || namespaceUri.isEmpty())

private fun XmlAttribute.isIdentifierAttribute(): Boolean =
    (localName == ID && (namespaceUri == XML_NAMESPACE || namespaceUri.isEmpty())) ||
        (localName == ATTRIBUTE_ITUNES_KEY && namespaceUri == ITUNES_NAMESPACE)

private class LineDraft(
    val beginMs: Long,
    val endMs: Long?,
    val text: String,
    val spans: List<TimedTextSpan>,
    val language: String?,
    val role: String?,
    val agentId: String?,
    val id: String?,
    val attributes: Map<String, String>,
)

private val TIMING_ATTRIBUTES = setOf(ATTRIBUTE_BEGIN, ATTRIBUTE_END, ATTRIBUTE_DUR)
private val APPLE_AUXILIARY_ROLES = setOf("x-translation", "x-roman", "x-bg")

private const val ELEMENT_TT = "tt"
private const val ELEMENT_P = "p"
private const val ELEMENT_SPAN = "span"
private const val ATTRIBUTE_BEGIN = "begin"
private const val ATTRIBUTE_END = "end"
private const val ATTRIBUTE_DUR = "dur"
private const val ATTRIBUTE_ROLE = "role"
private const val ATTRIBUTE_AGENT = "agent"
private const val ATTRIBUTE_ITUNES_KEY = "key"
