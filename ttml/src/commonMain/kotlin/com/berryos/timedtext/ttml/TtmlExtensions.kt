package com.berryos.timedtext.ttml

import com.berryos.timedtext.TimedTextExtension

/** TTML format extensions. */
public object TtmlExtensions {
    /** Apple `x-translation`, `x-roman` or `x-bg` role spans. */
    public val APPLE_AUXILIARY_TRACKS: TimedTextExtension = TimedTextExtension("ttml-apple-auxiliary-tracks")

    /** Apple `iTunesMetadata` sidecar translations or transliterations. */
    public val APPLE_SIDECAR_TRANSLATIONS: TimedTextExtension =
        TimedTextExtension("ttml-apple-sidecar-translations")

    /** Apple `itunes:timing` mode attribute. */
    public val APPLE_TIMING_MODE: TimedTextExtension = TimedTextExtension("ttml-apple-timing-mode")

    /** Apple `itunes:song-part` section attributes. */
    public val APPLE_SONG_PARTS: TimedTextExtension = TimedTextExtension("ttml-apple-song-parts")
}

internal fun detectTtmlExtensions(root: XmlElement): Set<TimedTextExtension> {
    val extensions = linkedSetOf<TimedTextExtension>()
    val elements = ArrayList<XmlElement>()
    elements += root
    root.collectDescendants(elements)

    elements.forEach { element ->
        if (element.localName == ELEMENT_ITUNES_METADATA) {
            extensions += TtmlExtensions.APPLE_SIDECAR_TRANSLATIONS
        }
        element.attributes.forEach { attribute ->
            if (attribute.isTtmlRole() && attribute.value in APPLE_AUXILIARY_ROLES) {
                extensions += TtmlExtensions.APPLE_AUXILIARY_TRACKS
            }
            if (attribute.namespaceUri == ITUNES_NAMESPACE) {
                when (attribute.localName) {
                    ATTRIBUTE_TIMING -> extensions += TtmlExtensions.APPLE_TIMING_MODE
                    ATTRIBUTE_SONG_PART, ATTRIBUTE_SONG_PART_CAMEL ->
                        extensions += TtmlExtensions.APPLE_SONG_PARTS
                }
            }
        }
    }
    return extensions
}

private fun XmlAttribute.isTtmlRole(): Boolean =
    localName == ATTRIBUTE_ROLE && (namespaceUri == TTM_NAMESPACE || namespaceUri.isEmpty())

private fun XmlElement.collectDescendants(output: MutableList<XmlElement>) {
    children.forEach { child ->
        if (child is XmlElement) {
            output += child
            child.collectDescendants(output)
        }
    }
}

private const val ELEMENT_ITUNES_METADATA = "iTunesMetadata"
private const val ATTRIBUTE_ROLE = "role"
private const val ATTRIBUTE_TIMING = "timing"
private const val ATTRIBUTE_SONG_PART = "song-part"
private const val ATTRIBUTE_SONG_PART_CAMEL = "songPart"
private val APPLE_AUXILIARY_ROLES = setOf("x-translation", "x-roman", "x-bg")
