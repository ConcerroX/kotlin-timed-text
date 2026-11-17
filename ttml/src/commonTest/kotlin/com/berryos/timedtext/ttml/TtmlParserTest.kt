package com.berryos.timedtext.ttml

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNull
import kotlin.test.assertTrue

class TtmlParserTest {
    @Test
    fun parsesLinesAndTiming() {
        val document = TtmlDocument.parse(
            """
            <tt xmlns="$TTML_NAMESPACE" xml:lang="en">
              <body>
                <div>
                  <p begin="00:00:01.000" end="00:00:02.500">First line</p>
                  <p begin="00:00:02.500" end="00:00:04.000">Second line</p>
                </div>
              </body>
            </tt>
            """.trimIndent(),
        )

        assertEquals("en", document.language)
        assertEquals(2, document.lines.size)
        assertEquals(1_000L, document.lines[0].beginMs)
        assertEquals(2_500L, document.lines[0].endMs)
        assertEquals("First line", document.lines[0].text)
        assertEquals("en", document.lines[0].language)
        assertEquals(4_000L, document.lines[1].endMs)
    }

    @Test
    fun derivesEndFromNextLine() {
        val lines = parseBody("<p begin=\"1s\">First</p><p begin=\"2s\">Second</p>").lines

        assertEquals(2_000L, lines[0].endMs)
        assertNull(lines[1].endMs)
    }

    @Test
    fun parsesWordSpans() {
        val line = parseBody(
            "<p begin=\"0s\" end=\"3s\">" +
                "<span begin=\"0s\" end=\"1s\">Hello </span>" +
                "<span begin=\"1s\" end=\"3s\">world</span>" +
                "</p>",
        ).lines.single()

        assertEquals("Hello world", line.text)
        assertEquals(listOf(0L, 1_000L), line.spans.map { it.beginMs })
        assertEquals(listOf(1_000L, 3_000L), line.spans.map { it.endMs })
        assertEquals(listOf("Hello ", "world"), line.spans.map { it.text })
    }

    @Test
    fun derivesSpanEndFromNextSpan() {
        val line = parseBody(
            "<p begin=\"0s\" end=\"3s\">" +
                "<span begin=\"0s\">Hello </span>" +
                "<span begin=\"1s\">world</span>" +
                "</p>",
        ).lines.single()

        assertEquals(listOf(1_000L, 3_000L), line.spans.map { it.endMs })
    }

    @Test
    fun supportsOffsetTime() {
        val lines = parseBody(
            "<p begin=\"1.5s\" end=\"2500ms\">Line</p>" +
                "<p begin=\"2m\" dur=\"1s\">Later</p>",
        ).lines

        assertEquals(1_500L, lines[0].beginMs)
        assertEquals(2_500L, lines[0].endMs)
        assertEquals(120_000L, lines[1].beginMs)
        assertEquals(121_000L, lines[1].endMs)
    }

    @Test
    fun supportsShortClockTime() {
        val line = parseBody("<p begin=\"01:02.5\" end=\"01:04\">Line</p>").lines.single()

        assertEquals(62_500L, line.beginMs)
        assertEquals(64_000L, line.endMs)
    }

    @Test
    fun supportsExplicitDuration() {
        val line = parseBody("<p begin=\"1s\" dur=\"2.5s\">Line</p>").lines.single()

        assertEquals(1_000L, line.beginMs)
        assertEquals(3_500L, line.endMs)
    }

    @Test
    fun keepsTextOutsideSpans() {
        val line = parseBody(
            "<p begin=\"0s\" end=\"3s\">Oh <span begin=\"1s\" end=\"2s\">yeah</span></p>",
        ).lines.single()

        assertEquals("Oh yeah", line.text)
        assertEquals(listOf("yeah"), line.spans.map { it.text })
    }

    @Test
    fun convertsBrToNewline() {
        val line = parseBody("<p begin=\"0s\" end=\"1s\">one<br/>two</p>").lines.single()

        assertEquals("one\ntwo", line.text)
    }

    @Test
    fun inheritsLanguageFromAncestors() {
        val document = TtmlDocument.parse(
            """
            <tt xmlns="$TTML_NAMESPACE" xml:lang="en">
              <body>
                <div xml:lang="ja">
                  <p begin="0s" end="1s">歌</p>
                </div>
              </body>
            </tt>
            """.trimIndent(),
        )

        assertEquals("en", document.language)
        assertEquals("ja", document.lines.single().language)
    }

    @Test
    fun decodesXmlEntities() {
        val line = parseBody("<p begin=\"0s\" end=\"1s\">Rock &amp; Roll</p>").lines.single()

        assertEquals("Rock & Roll", line.text)
    }

    @Test
    fun ignoresStylingAndUntimedSpans() {
        val line = parseBody(
            "<p begin=\"0s\" end=\"1s\"><span style=\"s1\">Line</span></p>",
        ).lines.single()

        assertEquals("Line", line.text)
        assertTrue(line.spans.isEmpty())
    }

    @Test
    fun findsLinesAndSpansByTime() {
        val document = parseBody(
            "<p begin=\"0s\" end=\"2s\"><span begin=\"0s\" end=\"1s\">one </span>" +
                "<span begin=\"1s\" end=\"2s\">two</span></p>" +
                "<p begin=\"2s\" end=\"3s\">next</p>",
        )

        assertEquals("one two", document.lineAt(500)?.text)
        assertEquals("one ", document.spanAt(500)?.text)
        assertEquals("two", document.spanAt(1_500)?.text)
        assertEquals("next", document.lineAt(2_500)?.text)
        assertNull(document.lineAt(-1))
    }

    @Test
    fun rejectsNonTtmlRoot() {
        assertFailsWith<TtmlParseException> { TtmlDocument.parse("<foo/>") }
    }

    @Test
    fun rejectsMalformedXml() {
        assertFailsWith<TtmlParseException> { TtmlDocument.parse("<tt><body>") }
    }

    private fun parseBody(body: String): TtmlDocument = TtmlDocument.parse(
        "<tt xmlns=\"$TTML_NAMESPACE\"><body><div>$body</div></body></tt>",
    )

    private companion object {
        const val TTML_NAMESPACE = "http://www.w3.org/ns/ttml"
    }
}
