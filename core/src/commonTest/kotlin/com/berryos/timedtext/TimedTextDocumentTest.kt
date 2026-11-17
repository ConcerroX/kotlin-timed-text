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
    fun returnsNullForEmptyDocument() {
        assertNull(TimedTextDocument(emptyList()).lineAt(0))
    }

    private fun line(beginMs: Long): TimedTextLine = TimedTextLine(beginMs, text = "line $beginMs")
}
