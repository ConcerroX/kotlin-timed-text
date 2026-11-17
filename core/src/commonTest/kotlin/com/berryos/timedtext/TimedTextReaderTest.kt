package com.berryos.timedtext

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class TimedTextReaderTest {
    @Test
    fun usesFirstMatchingParser() {
        val first = FakeParser("first") { it.startsWith("a") }
        val second = FakeParser("second") { it.startsWith("b") }
        val reader = TimedTextReader(first, second)

        assertEquals(TimedTextFormat("first"), reader.detect("alpha"))
        assertEquals(TimedTextFormat("second"), reader.detect("beta"))
        assertEquals(first, (reader.parse("alpha") as FakeText).parser)
        assertNull(reader.detect("gamma"))
        assertNull(reader.parse("gamma"))
    }

    private class FakeParser(
        name: String,
        private val match: (String) -> Boolean,
    ) : TimedTextParser {
        override val format: TimedTextFormat = TimedTextFormat(name)

        override fun matches(text: String): Boolean = match(text)

        override fun parse(text: String): TimedText = FakeText(this)
    }

    private class FakeText(val parser: FakeParser) : TimedText {
        override val format: TimedTextFormat get() = parser.format
        override val extensions: Set<TimedTextExtension> get() = emptySet()
        override val document: TimedTextDocument get() = TimedTextDocument(emptyList())
    }
}
