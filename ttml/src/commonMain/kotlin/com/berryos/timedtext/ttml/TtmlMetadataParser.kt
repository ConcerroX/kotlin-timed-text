package com.berryos.timedtext.ttml

internal fun parseMetadata(root: XmlElement): TtmlMetadata {
    val blocks = root.children.filterIsInstance<XmlElement>()
        .filter { it.localName == ELEMENT_HEAD }
        .flatMap { head ->
            head.children.filterIsInstance<XmlElement>().filter { it.localName == ELEMENT_METADATA }
        }
    if (blocks.isEmpty()) return TtmlMetadata()

    val titles = ArrayList<String>()
    val descriptions = ArrayList<String>()
    val copyrights = ArrayList<String>()
    val agents = ArrayList<TtmlAgent>()

    blocks.forEach { block ->
        block.children.filterIsInstance<XmlElement>().forEach { child ->
            when {
                child.isMetadataElement(ELEMENT_TITLE) -> child.metadataText()?.let(titles::add)
                child.isMetadataElement(ELEMENT_DESCRIPTION) -> child.metadataText()?.let(descriptions::add)
                child.isMetadataElement(ELEMENT_COPYRIGHT) -> child.metadataText()?.let(copyrights::add)
                child.isMetadataElement(ELEMENT_AGENT) -> parseAgent(child)?.let(agents::add)
            }
        }
    }

    return TtmlMetadata(
        title = titles.firstOrNull(),
        description = descriptions.firstOrNull(),
        copyright = copyrights.firstOrNull(),
        agents = agents,
    )
}

private fun XmlElement.isMetadataElement(localName: String): Boolean =
    this.localName == localName && (namespaceUri == TTM_NAMESPACE || namespaceUri.isEmpty())

private fun XmlElement.metadataText(): String? = textContent().trim().takeIf { it.isNotEmpty() }

private fun parseAgent(element: XmlElement): TtmlAgent? {
    val id = element.xmlId() ?: return null
    val names = element.children.filterIsInstance<XmlElement>()
        .filter { it.isMetadataElement(ELEMENT_NAME) }
        .mapNotNull { it.metadataText() }
    return TtmlAgent(id = id, type = element.attribute(ATTRIBUTE_TYPE), names = names)
}

private const val ELEMENT_HEAD = "head"
private const val ELEMENT_METADATA = "metadata"
private const val ELEMENT_TITLE = "title"
private const val ELEMENT_DESCRIPTION = "desc"
private const val ELEMENT_COPYRIGHT = "copyright"
private const val ELEMENT_AGENT = "agent"
private const val ELEMENT_NAME = "name"
private const val ATTRIBUTE_TYPE = "type"
