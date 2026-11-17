package com.berryos.timedtext.ttml

internal const val ITUNES_NAMESPACE = "http://music.apple.com/lyric-ttml-internal"

internal fun XmlElement.itunesAttribute(localName: String): String? =
    attributes.firstOrNull { it.localName == localName && it.namespaceUri == ITUNES_NAMESPACE }?.value

internal data class AppleSidecar(
    val translations: Map<String, List<TtmlTextTrack>>,
    val transliterations: Map<String, List<TtmlTextTrack>>,
)

internal fun parseAppleSidecar(root: XmlElement): AppleSidecar {
    val translations = linkedMapOf<String, MutableList<TtmlTextTrack>>()
    val transliterations = linkedMapOf<String, MutableList<TtmlTextTrack>>()

    val elements = ArrayList<XmlElement>()
    root.collectDescendants(elements)
    elements.filter { it.localName == ELEMENT_ITUNES_METADATA }.forEach { metadata ->
        metadata.childByLocalName(ELEMENT_TRANSLATIONS)?.let {
            collectTracks(it, ELEMENT_TRANSLATION, translations)
        }
        metadata.childByLocalName(ELEMENT_TRANSLITERATIONS)?.let {
            collectTracks(it, ELEMENT_TRANSLITERATION, transliterations)
        }
    }

    return AppleSidecar(translations.freeze(), transliterations.freeze())
}

private fun XmlElement.collectDescendants(output: MutableList<XmlElement>) {
    children.forEach { child ->
        if (child is XmlElement) {
            output += child
            child.collectDescendants(output)
        }
    }
}

private fun XmlElement.childByLocalName(localName: String): XmlElement? =
    children.filterIsInstance<XmlElement>().firstOrNull { it.localName == localName }

private fun collectTracks(
    container: XmlElement,
    trackElementName: String,
    output: MutableMap<String, MutableList<TtmlTextTrack>>,
) {
    container.children.filterIsInstance<XmlElement>()
        .filter { it.localName == trackElementName }
        .forEach { track ->
            val language = track.xmlLanguage()
            track.children.filterIsInstance<XmlElement>()
                .filter { it.localName == ELEMENT_TEXT }
                .forEach { textElement ->
                    val forId = textElement.attribute(ATTRIBUTE_FOR)?.trim()
                    if (!forId.isNullOrEmpty()) {
                        output.getOrPut(forId) { mutableListOf() } += TtmlTextTrack(
                            language = language,
                            text = textElement.textContent().trim(),
                        )
                    }
                }
        }
}

private fun Map<String, MutableList<TtmlTextTrack>>.freeze(): Map<String, List<TtmlTextTrack>> =
    mapValuesTo(linkedMapOf()) { it.value.toList() }

private const val ELEMENT_ITUNES_METADATA = "iTunesMetadata"
private const val ELEMENT_TRANSLATIONS = "translations"
private const val ELEMENT_TRANSLITERATIONS = "transliterations"
private const val ELEMENT_TRANSLATION = "translation"
private const val ELEMENT_TRANSLITERATION = "transliteration"
private const val ELEMENT_TEXT = "text"
private const val ATTRIBUTE_FOR = "for"
