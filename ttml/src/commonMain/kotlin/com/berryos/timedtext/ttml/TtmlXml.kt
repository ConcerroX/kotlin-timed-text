package com.berryos.timedtext.ttml

import nl.adaptivity.xmlutil.EventType
import nl.adaptivity.xmlutil.XmlException
import nl.adaptivity.xmlutil.XmlReader
import nl.adaptivity.xmlutil.xmlStreaming

internal fun readTree(text: String): XmlElement? {
    val reader = xmlStreaming.newReader(text, expandEntities = true)
    try {
        return TreeBuilder().read(reader)
    } catch (exception: XmlException) {
        throw TtmlParseException("Malformed XML", exception)
    } finally {
        reader.close()
    }
}

private class TreeBuilder {
    private var root: XmlElement? = null
    private var current: XmlElement? = null

    fun read(reader: XmlReader): XmlElement? {
        while (reader.hasNext()) {
            when (reader.next()) {
                EventType.START_ELEMENT -> startElement(reader)
                EventType.END_ELEMENT -> current = current?.parent
                EventType.TEXT, EventType.CDSECT, EventType.IGNORABLE_WHITESPACE ->
                    current?.children?.add(XmlText(reader.text))
                else -> Unit
            }
        }
        return root
    }

    private fun startElement(reader: XmlReader) {
        val parent = current
        val element = XmlElement(reader.namespaceURI, reader.localName, readAttributes(reader), parent)
        if (parent == null) {
            if (root == null) root = element
        } else {
            parent.children += element
        }
        current = element
    }
}

private fun readAttributes(reader: XmlReader): List<XmlAttribute> {
    val attributes = ArrayList<XmlAttribute>(reader.attributeCount)
    for (index in 0 until reader.attributeCount) {
        attributes += XmlAttribute(
            namespaceUri = reader.getAttributeNamespace(index).ifEmpty { null },
            localName = reader.getAttributeLocalName(index),
            value = reader.getAttributeValue(index),
        )
    }
    return attributes
}

internal fun XmlElement.attribute(namespaceUri: String?, localName: String): String? =
    attributes.firstOrNull {
        it.namespaceUri == namespaceUri && it.localName == localName
    }?.value

internal fun XmlElement.attribute(localName: String): String? =
    attribute(TTML_NAMESPACE, localName) ?: attribute(null, localName)

internal fun XmlElement.xmlLanguage(): String? =
    attribute(XML_NAMESPACE, LANG) ?: attribute(null, LANG)

internal fun XmlAttribute.isXmlLanguage(): Boolean =
    localName == LANG && (namespaceUri == XML_NAMESPACE || namespaceUri == null)

internal fun XmlElement.parameterAttribute(localName: String): String? =
    attribute(TTP_NAMESPACE, localName) ?: attribute(null, localName)

internal fun XmlElement.ttmAttribute(localName: String): String? =
    attribute(TTM_NAMESPACE, localName) ?: attribute(null, localName)

internal fun XmlElement.xmlId(): String? =
    attribute(XML_NAMESPACE, ID) ?: attribute(null, ID)

internal fun XmlElement.collectDescendants(output: MutableList<XmlElement>) {
    children.forEach { child ->
        if (child is XmlElement) {
            output += child
            child.collectDescendants(output)
        }
    }
}

internal sealed interface XmlNode

internal class XmlText(val value: String) : XmlNode

internal class XmlElement(
    val namespaceUri: String,
    val localName: String,
    val attributes: List<XmlAttribute>,
    val parent: XmlElement?,
) : XmlNode {
    val children: MutableList<XmlNode> = mutableListOf()
}

internal class XmlAttribute(
    val namespaceUri: String?,
    val localName: String,
    val value: String,
)

internal const val TTML_NAMESPACE = TtmlNamespaces.TTML
internal const val TTM_NAMESPACE = TtmlNamespaces.TTM
internal const val TTP_NAMESPACE = TtmlNamespaces.TTP
internal const val XML_NAMESPACE = TtmlNamespaces.XML
internal const val LANG = "lang"
internal const val ID = "id"
internal const val ELEMENT_BR = "br"
