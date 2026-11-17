package com.berryos.timedtext

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class TimedTextDocumentTest {
    @Test
    fun findsLineAtOrBeforeTime() {
        val document = TimedTextDocument(listOf(line(0), line(1_000), line(2_000)))

        assertNull(document.lineAt(-1))
        assertEquals(0L, document.lineAt(0)?.beginMs)
        assertEquals(0L, document.lineAt(999)?.beginMs)
        assertEquals(1_000L, document.lineAt(1_000)?.beginMs)
        assertEquals(2_000L, document.lineAt(5_000)?.beginMs)
    }

    @Test
    fun findsSpanAtOrBeforeTime() {
        val document = TimedTextDocument(
            listOf(
                TimedTextLine(
                    beginMs = 1_000,
                    text = "one two",
                    spans = listOf(
                        TimedTextSpan(1_000, text = "one "),
                        TimedTextSpan(1_500, text = "two"),
                    ),
                ),
            ),
        )

        assertNull(document.spanAt(999))
        assertEquals("one ", document.spanAt(1_000)?.text)
        assertEquals("one ", document.spanAt(1_499)?.text)
        assertEquals("two", document.spanAt(1_500)?.text)
    }

    @Test
    fun normalizesLinesAndSpans() {
        val document = TimedTextDocument(
            listOf(
                TimedTextLine(
                    beginMs = 2_000,
                    endMs = 500,
                    text = "late",
                    spans = listOf(
                        TimedTextSpan(1_800, 3_000, "b"),
                        TimedTextSpan(900, 1_200, "a"),
                    ),
                ),
                TimedTextLine(beginMs = 1_000, text = "early"),
            ),
        ).normalized()

        assertEquals(listOf(1_000L, 2_000L), document.lines.map { it.beginMs })
        val late = document.lines[1]
        assertEquals(2_000L, late.endMs)
        assertEquals(listOf(2_000L, 2_000L), late.spans.map { it.beginMs })
        assertEquals(listOf(2_000L, 2_000L), late.spans.map { it.endMs })
    }

    @Test
    fun returnsNullForEmptyDocument() {
        val document = TimedTextDocument(emptyList())

        assertNull(document.lineAt(0))
        assertNull(document.spanAt(0))
    }

    private fun line(beginMs: Long): TimedTextLine = TimedTextLine(beginMs, text = "line $beginMs")
}
