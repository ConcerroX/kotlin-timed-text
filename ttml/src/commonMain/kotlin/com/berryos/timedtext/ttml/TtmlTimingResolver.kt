package com.berryos.timedtext.ttml

internal class TtmlTimingResolver(
    root: XmlElement,
    private val timing: TtmlTiming,
) {
    private val ids = HashMap<String, XmlElement>()
    private val beginCache = HashMap<XmlElement, Long>()
    private val endCache = HashMap<XmlElement, Long?>()
    private val timeCache = HashMap<Pair<XmlElement, String>, Long?>()
    private val beginActive = HashSet<XmlElement>()
    private val endActive = HashSet<XmlElement>()

    init {
        root.collectIds(ids)
    }

    fun beginOf(element: XmlElement): Long {
        beginCache[element]?.let { return it }
        val parentBegin = element.parent?.let(::beginOf) ?: 0L
        if (!beginActive.add(element)) return parentBegin
        try {
            val explicit = timeAttribute(element, ATTRIBUTE_BEGIN)
            val begin = (explicit ?: parentBegin).coerceAtLeast(parentBegin)
            beginCache[element] = begin
            return begin
        } finally {
            beginActive.remove(element)
        }
    }

    fun endOf(element: XmlElement): Long? {
        if (endCache.containsKey(element)) return endCache[element]
        if (!endActive.add(element)) return null
        try {
            val parentEnd = element.parent?.let(::endOf)
            val begin = beginOf(element)
            val explicitEnd = timeAttribute(element, ATTRIBUTE_END)
            val duration = timeAttribute(element, ATTRIBUTE_DUR)
            val end = explicitEnd
                ?: duration?.let { begin + it }
                ?: nextSiblingBegin(element)
                ?: parentEnd
            val clipped = end
                ?.coerceAtMost(parentEnd ?: end)
                ?.coerceAtLeast(begin)
            endCache[element] = clipped
            return clipped
        } finally {
            endActive.remove(element)
        }
    }

    fun timeAttribute(element: XmlElement, name: String): Long? {
        val key = element to name
        if (timeCache.containsKey(key)) return timeCache[key]
        val value = element.attribute(name)?.trim()?.let { raw ->
            parseTtmlTime(raw, timing) ?: resolveSyncbase(raw)
        }
        timeCache[key] = value
        return value
    }

    private fun resolveSyncbase(raw: String): Long? {
        val match = SYNCBASE.matchEntire(raw) ?: return null
        val reference = ids[match.groupValues[1]] ?: return null
        val base = if (match.groupValues[2] == BEGIN) {
            beginOf(reference)
        } else {
            endOf(reference) ?: return null
        }
        val offsetText = match.groupValues[4]
        if (offsetText.isEmpty()) return base
        val offset = parseTtmlTime(offsetText, timing) ?: return null
        val signed = if (match.groupValues[3] == "-") -offset else offset
        return (base + signed).coerceAtLeast(0)
    }

    private fun nextSiblingBegin(element: XmlElement): Long? {
        val siblings = element.parent?.children?.filterIsInstance<XmlElement>() ?: return null
        val index = siblings.indexOf(element)
        if (index < 0) return null
        return siblings.drop(index + 1).firstOrNull()?.let(::beginOf)
    }

    private companion object {
        const val BEGIN = "begin"
        val SYNCBASE = Regex("(.+)\\.(begin|end)(?:([+-])(.+))?")
    }
}

private const val ATTRIBUTE_BEGIN = "begin"
private const val ATTRIBUTE_END = "end"
private const val ATTRIBUTE_DUR = "dur"

private fun XmlElement.collectIds(output: MutableMap<String, XmlElement>) {
    xmlId()?.let { id -> if (!output.containsKey(id)) output[id] = this }
    children.filterIsInstance<XmlElement>().forEach { it.collectIds(output) }
}
