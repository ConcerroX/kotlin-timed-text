package com.berryos.timedtext.ttml

import com.berryos.timedtext.AppleLineExtensions
import com.berryos.timedtext.TimedTextDocument
import com.berryos.timedtext.TimedTextLine
import com.berryos.timedtext.TimedTextLineExtensions
import com.berryos.timedtext.TimedTextSpan

internal fun parseTtml(text: String, options: TtmlParseOptions): TtmlDocument {
    val root = readTree(text) ?: throw TtmlParseException("No root element")
    if (root.localName != ELEMENT_TT) {
        throw TtmlParseException("Not a TTML document: missing tt root")
    }

    val language = root.xmlLanguage()
    val timing = parseTtmlTiming(root)
    val context = ParseContext(options.appleExtensions, TtmlTimingResolver(root, timing))
    val drafts = ArrayList<LineDraft>()
    root.collectContainerLines(language, false, null, context, drafts)
    val apple = if (options.appleExtensions) {
        val sidecar = parseAppleSidecar(root)
        TtmlAppleExtensions(
            timingMode = root.itunesAttribute(ATTRIBUTE_ITUNES_TIMING),
            translations = sidecar.translations,
            transliterations = sidecar.transliterations,
        )
    } else {
        null
    }

    return TtmlDocument(
        document = TimedTextDocument(resolveLines(drafts)),
        language = language,
        source = text,
        rootAttributes = root.sourceAttributes(
            excludeLanguage = true,
            excludeApple = options.appleExtensions,
        ),
        metadata = parseMetadata(root),
        apple = apple,
        durationMs = context.resolver.endOf(root)
            ?: root.children.filterIsInstance<XmlElement>()
                .firstOrNull { it.localName == ELEMENT_BODY }
                ?.let(context.resolver::endOf)
            ?: drafts.maxOfOrNull { it.endMs ?: it.beginMs },
        extensions = detectTtmlExtensions(text),
    )
}

private fun XmlElement.collectContainerLines(
    inheritedLanguage: String?,
    inheritedSpacePreserve: Boolean,
    inheritedSongPart: String?,
    context: ParseContext,
    output: MutableList<LineDraft>,
) {
    children.filterIsInstance<XmlElement>().forEach { child ->
        val beginMs = context.resolver.beginOf(child)
        val endMs = context.resolver.endOf(child)
        val language = child.xmlLanguage() ?: inheritedLanguage
        val preserve = child.xmlSpacePreserve() ?: inheritedSpacePreserve
        val songPart = child.songPart(context) ?: inheritedSongPart
        if (child.localName == ELEMENT_P) {
            output += child.buildLine(beginMs, endMs, language, preserve, songPart, context)
        } else {
            child.collectContainerLines(language, preserve, songPart, context, output)
        }
    }
}

private fun XmlElement.songPart(context: ParseContext): String? {
    if (!context.appleExtensions) return null
    return itunesAttribute(ATTRIBUTE_ITUNES_SONG_PART)
        ?: itunesAttribute(ATTRIBUTE_ITUNES_SONG_PART_CAMEL)
}

private fun XmlElement.buildLine(
    beginMs: Long,
    endMs: Long?,
    language: String?,
    spacePreserve: Boolean,
    songPart: String?,
    context: ParseContext,
): LineDraft {
    val text = StringBuilder()
    val spans = ArrayList<TimedTextSpan>()
    val role = ttmAttribute(ATTRIBUTE_ROLE)
    val agentId = ttmAttribute(ATTRIBUTE_AGENT)
    appendContent(
        text = text,
        spans = spans,
        lineBeginMs = beginMs,
        spacePreserve = spacePreserve,
        context = context,
        inherited = SpanContext(role = role, agentId = agentId),
    )
    val rawText = text.toString()
    return LineDraft(
        beginMs = beginMs,
        endMs = endMs,
        text = if (spacePreserve) rawText else rawText.replace(MULTIPLE_SPACES, " ").trim(' '),
        spans = spans,
        language = language,
        role = role,
        agentId = agentId,
        id = itunesAttribute(ATTRIBUTE_ITUNES_KEY) ?: xmlId(),
        songPart = songPart,
        attributes = sourceAttributes(
            excludeLanguage = true,
            excludeIdentifiers = true,
            excludeApple = context.appleExtensions,
        ),
    )
}

private fun XmlElement.appendContent(
    text: StringBuilder,
    spans: MutableList<TimedTextSpan>,
    lineBeginMs: Long,
    spacePreserve: Boolean,
    context: ParseContext,
    inherited: SpanContext,
) {
    children.forEach { child ->
        when (child) {
            is XmlText -> if (!inherited.auxiliary) text.appendTextValue(child.value, spacePreserve)
            is XmlElement -> {
                val childPreserve = child.xmlSpacePreserve() ?: spacePreserve
                child.appendElement(text, spans, lineBeginMs, childPreserve, context, inherited)
            }
        }
    }
}

private fun XmlElement.appendElement(
    text: StringBuilder,
    spans: MutableList<TimedTextSpan>,
    lineBeginMs: Long,
    spacePreserve: Boolean,
    context: ParseContext,
    inherited: SpanContext,
) {
    when (localName) {
        ELEMENT_BR -> if (!inherited.auxiliary) text.append('\n')
        ELEMENT_SPAN -> appendSpan(text, spans, lineBeginMs, spacePreserve, context, inherited)
        else -> appendContent(text, spans, lineBeginMs, spacePreserve, context, inherited)
    }
}

private fun XmlElement.appendSpan(
    text: StringBuilder,
    spans: MutableList<TimedTextSpan>,
    lineBeginMs: Long,
    spacePreserve: Boolean,
    context: ParseContext,
    inherited: SpanContext,
) {
    if (!hasOwnTiming(context) && !hasSpanMetadata()) {
        appendContent(text, spans, lineBeginMs, spacePreserve, context, inherited)
        return
    }

    val span = resolveSpanContext(context, inherited, lineBeginMs)
    if (hasStructuredDescendant(context)) {
        appendContent(text, spans, lineBeginMs, spacePreserve, context, span)
        return
    }

    appendLeafSpan(text, spans, spacePreserve, span)
}

private fun XmlElement.appendLeafSpan(
    text: StringBuilder,
    spans: MutableList<TimedTextSpan>,
    spacePreserve: Boolean,
    span: SpanContext,
) {
    val content = textContent(spacePreserve)
    if (!span.auxiliary) text.appendTextValue(content, spacePreserve)
    spans += TimedTextSpan(
        beginMs = span.beginMs ?: 0L,
        endMs = span.endMs,
        text = content,
        attributes = sourceAttributes(excludeLanguage = false),
        role = span.role,
        agentId = span.agentId,
    )
}

private fun resolveLines(drafts: List<LineDraft>): List<TimedTextLine> {
    val sorted = drafts.sortedBy { it.beginMs }
    return sorted.mapIndexed { index, draft ->
        val endMs = draft.endMs ?: sorted.getOrNull(index + 1)?.beginMs
        val spans = draft.spans.mapIndexed { spanIndex, span ->
            val spanBegin = span.beginMs.coerceAtLeast(draft.beginMs)
            val rawSpanEnd = span.endMs ?: draft.spans.getOrNull(spanIndex + 1)?.beginMs ?: endMs
            val spanEnd = rawSpanEnd
                ?.coerceAtMost(endMs ?: rawSpanEnd)
                ?.coerceAtLeast(spanBegin)
            span.copy(beginMs = spanBegin, endMs = spanEnd)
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
            extensions = draft.songPart?.let { songPart ->
                TimedTextLineExtensions(apple = AppleLineExtensions(songPart = songPart))
            } ?: TimedTextLineExtensions(),
        )
    }
}

private fun XmlElement.sourceAttributes(
    excludeLanguage: Boolean,
    excludeIdentifiers: Boolean = false,
    excludeApple: Boolean = false,
): Map<String, String> =
    attributes.filterNot { attribute ->
        attribute.localName in TIMING_ATTRIBUTES ||
            attribute.isTtmlMetadataAttribute() ||
            (excludeLanguage && attribute.isXmlLanguage()) ||
            (excludeIdentifiers && attribute.isIdentifierAttribute()) ||
            (excludeApple && attribute.isAppleModeledAttribute())
    }.associate { it.qualifiedName to it.value }

private class LineDraft(
    val beginMs: Long,
    val endMs: Long?,
    val text: String,
    val spans: List<TimedTextSpan>,
    val language: String?,
    val role: String?,
    val agentId: String?,
    val id: String?,
    val songPart: String?,
    val attributes: Map<String, String>,
)

private val TIMING_ATTRIBUTES = setOf(ATTRIBUTE_BEGIN, ATTRIBUTE_END, ATTRIBUTE_DUR)
private val APPLE_AUXILIARY_ROLES = setOf("x-translation", "x-roman", "x-bg")
private val MULTIPLE_SPACES = Regex(" {2,}")

private const val ELEMENT_TT = "tt"
private const val ELEMENT_BODY = "body"
private const val ELEMENT_P = "p"
private const val ELEMENT_SPAN = "span"
private const val ATTRIBUTE_BEGIN = "begin"
private const val ATTRIBUTE_END = "end"
private const val ATTRIBUTE_DUR = "dur"
private const val ATTRIBUTE_ROLE = "role"
private const val ATTRIBUTE_AGENT = "agent"
private const val ATTRIBUTE_ITUNES_KEY = "key"
private const val ATTRIBUTE_ITUNES_TIMING = "timing"
private const val ATTRIBUTE_ITUNES_SONG_PART = "song-part"
private const val ATTRIBUTE_ITUNES_SONG_PART_CAMEL = "songPart"
