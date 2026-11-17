package com.berryos.timedtext.lrc

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

class LrcParserTest {
    @Test
    fun parsesIdTagsAndLines() {
        val document = LrcDocument.parse(
            """
            [ti:Song]
            [ar:Artist]
            [al:Album]
            [00:01.00]First line
            [00:02.50]Second line
            """.trimIndent(),
        )

        assertEquals("Song", document.metadata.title)
        assertEquals("Artist", document.metadata.artist)
        assertEquals("Album", document.metadata.album)
        assertEquals(2, document.lines.size)
        assertEquals(1_000L, document.lines[0].beginMs)
        assertEquals(2_500L, document.lines[0].endMs)
        assertEquals("First line", document.lines[0].text)
        assertEquals(2_500L, document.lines[1].beginMs)
        assertNull(document.lines[1].endMs)
    }

    @Test
    fun expandsMultipleTimestampsIntoOneLineEach() {
        val lines = LrcDocument.parse("[00:10.00][00:20.00]Chorus").lines

        assertEquals(listOf(10_000L, 20_000L), lines.map { it.beginMs })
        assertEquals(listOf(20_000L, null), lines.map { it.endMs })
        assertTrue(lines.all { it.text == "Chorus" })
    }

    @Test
    fun supportsTimestampPrecisionVariants() {
        val lines = LrcDocument.parse(
            """
            [00:12.345]Millis
            [00:13:34]Colon
            [00:14.5]Tenths
            """.trimIndent(),
        ).lines

        assertEquals(listOf(12_345L, 13_340L, 14_500L), lines.map { it.beginMs })
    }

    @Test
    fun appliesOffsetWhenLookingUpLines() {
        val earlier = LrcDocument.parse("[offset:+500]\n[00:10.00]Line")
        assertEquals(500L, earlier.offsetMs)
        assertNull(earlier.lineAt(9_499))
        assertEquals("Line", earlier.lineAt(9_500)?.text)

        val later = LrcDocument.parse("[offset:-500]\n[00:10.00]Line")
        assertEquals(-500L, later.offsetMs)
        assertNull(later.lineAt(10_499))
        assertEquals("Line", later.lineAt(10_500)?.text)
    }

    @Test
    fun handlesBomAndCrLf() {
        val document = LrcDocument.parse("﻿[ti:Song]\r\n[00:01.00]Line\r\n")

        assertEquals("Song", document.metadata.title)
        assertEquals(1, document.lines.size)
        assertEquals("Line", document.lines.single().text)
    }

    @Test
    fun ignoresLinesWithoutTimestamps() {
        val document = LrcDocument.parse("not a lyric\n[00:xx.xx]bad\n[00:01.00]Good")

        assertEquals(1, document.lines.size)
        assertEquals("Good", document.lines.single().text)
    }

    @Test
    fun keepsEmptyTimestampAsClearingLine() {
        val lines = LrcDocument.parse("[00:01.00]Line\n[00:02.00]").lines

        assertEquals("", lines[1].text)
        assertEquals(2_000L, lines[1].beginMs)
        assertNull(lines[1].endMs)
    }

    @Test
    fun preservesUnknownAndRepeatedTags() {
        val document = LrcDocument.parse("[ar:A]\n[ar:B]\n[mood:Calm]\n[00:01.00]Line")

        assertEquals(listOf("A", "B"), document.metadata.tags["ar"])
        assertEquals("A", document.metadata.artist)
        assertEquals(listOf("Calm"), document.metadata.tags["mood"])
        assertTrue(document.toLrc().contains("[ar:A]\n[ar:B]\n"))
        assertTrue(document.toLrc().contains("[mood:Calm]\n"))
    }

    @Test
    fun usesLengthForFinalLineEnd() {
        val document = LrcDocument.parse("[length:03:20]\n[00:10.00]Last")

        assertEquals(200_000L, document.metadata.lengthMs)
        assertEquals(200_000L, document.lines.single().endMs)
    }

    @Test
    fun parsesLengthWithFraction() {
        val document = LrcDocument.parse("[length:2:50.5]\n[00:10.00]Line")

        assertEquals(170_500L, document.metadata.lengthMs)
    }

    @Test
    fun sortsLinesByTime() {
        val lines = LrcDocument.parse("[00:05.00]Second\n[00:01.00]First").lines

        assertEquals(listOf("First", "Second"), lines.map { it.text })
    }

    @Test
    fun supportsLargeMinuteValues() {
        val lines = LrcDocument.parse("[123:45.67]Long").lines

        assertEquals(7_425_670L, lines.single().beginMs)
    }

    @Test
    fun treatsEnhancedWordTagsAsPlainText() {
        val document = LrcDocument.parse("[00:01.00]<00:02.00>Hello")
        val line = document.lines.single()

        assertEquals("<00:02.00>Hello", line.text)
        assertTrue(document.toLrc().contains("[00:01.00]<00:02.00>Hello"))
    }

    @Test
    fun roundTripsStandardDocument() {
        val source = """
            [ti:Song]
            [ar:Artist]
            [mood:Calm]
            [offset:-250]
            [00:01.00]First
            [00:02.50]Second
        """.trimIndent()

        val first = LrcDocument.parse(source)
        val second = LrcDocument.parse(first.toLrc())

        assertEquals(first.metadata, second.metadata)
        assertEquals(first.lines, second.lines)
    }
}
