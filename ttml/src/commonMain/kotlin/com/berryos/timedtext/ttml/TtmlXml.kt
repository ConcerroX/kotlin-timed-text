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
            namespaceUri = reader.getAttributeNamespace(index),
            prefix = reader.getAttributePrefix(index),
            localName = reader.getAttributeLocalName(index),
            value = reader.getAttributeValue(index),
        )
    }
    return attributes
}

internal fun XmlElement.attribute(localName: String): String? =
    attributes.firstOrNull {
        it.localName == localName && (it.namespaceUri.isEmpty() || it.namespaceUri == TTML_NAMESPACE)
    }?.value ?: attributes.firstOrNull { it.localName == localName }?.value

internal fun XmlElement.xmlLanguage(): String? =
    attributes.firstOrNull {
        it.localName == LANG && (it.namespaceUri == XML_NAMESPACE || it.namespaceUri.isEmpty())
    }?.value

internal fun XmlAttribute.isXmlLanguage(): Boolean =
    localName == LANG && (namespaceUri == XML_NAMESPACE || namespaceUri.isEmpty())

internal fun XmlElement.timeAttribute(name: String, timing: TtmlTiming = TtmlTiming.DEFAULT): Long? =
    attribute(name)?.let { parseTtmlTime(it, timing) }

internal fun XmlElement.parameterAttribute(localName: String): String? =
    attributes.firstOrNull {
        it.localName == localName && it.namespaceUri == TTP_NAMESPACE
    }?.value ?: attributes.firstOrNull {
        it.localName == localName && it.namespaceUri.isEmpty()
    }?.value

internal fun XmlElement.ttmAttribute(localName: String): String? =
    attributes.firstOrNull {
        it.localName == localName && it.namespaceUri == TTM_NAMESPACE
    }?.value ?: attributes.firstOrNull {
        it.localName == localName && it.namespaceUri.isEmpty()
    }?.value

internal fun XmlElement.xmlId(): String? =
    attributes.firstOrNull {
        it.localName == ID && (it.namespaceUri == XML_NAMESPACE || it.namespaceUri.isEmpty())
    }?.value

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
    val namespaceUri: String,
    val prefix: String,
    val localName: String,
    val value: String,
) {
    val qualifiedName: String get() = if (prefix.isEmpty()) localName else "$prefix:$localName"
}

internal const val TTML_NAMESPACE = "http://www.w3.org/ns/ttml"
internal const val TTM_NAMESPACE = "http://www.w3.org/ns/ttml#metadata"
internal const val TTP_NAMESPACE = "http://www.w3.org/ns/ttml#parameter"
internal const val XML_NAMESPACE = "http://www.w3.org/XML/1998/namespace"
internal const val LANG = "lang"
internal const val ID = "id"
internal const val ELEMENT_BR = "br"
