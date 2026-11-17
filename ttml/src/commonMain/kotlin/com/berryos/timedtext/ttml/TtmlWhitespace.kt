package com.berryos.timedtext.ttml

internal fun XmlElement.xmlSpacePreserve(): Boolean? =
    attributes.firstOrNull {
        it.localName == SPACE && (it.namespaceUri == XML_NAMESPACE || it.namespaceUri.isEmpty())
    }?.value?.trim()?.let { value ->
        when (value) {
            PRESERVE -> true
            DEFAULT -> false
            else -> null
        }
    }

internal fun StringBuilder.appendTextValue(value: String, preserve: Boolean) {
    if (preserve) {
        append(value)
    } else {
        append(WHITESPACE_RUN.replace(value, " "))
    }
}

internal fun XmlElement.textContent(preserve: Boolean = false): String {
    val text = StringBuilder()
    appendTextContent(text, preserve)
    return text.toString()
}

private fun XmlElement.appendTextContent(text: StringBuilder, preserve: Boolean) {
    children.forEach { child ->
        when (child) {
            is XmlText -> text.appendTextValue(child.value, preserve)
            is XmlElement -> {
                if (child.localName == ELEMENT_BR) {
                    text.append('\n')
                } else {
                    child.appendTextContent(text, child.xmlSpacePreserve() ?: preserve)
                }
            }
        }
    }
}

private const val SPACE = "space"
private const val PRESERVE = "preserve"
private const val DEFAULT = "default"
private val WHITESPACE_RUN = Regex("[\\t\\r\\n ]+")
