package com.berryos.timedtext.ttml

import com.berryos.timedtext.TimedTextAttribute
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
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
    fun preservesUnmodeledAttributesAndSource() {
        val source = """
            <tt xmlns="$TTML_NAMESPACE"
                xmlns:tts="http://www.w3.org/ns/ttml#styling"
                xmlns:ttp="http://www.w3.org/ns/ttml#parameter"
                xmlns:ttm="http://www.w3.org/ns/ttml#metadata"
                xml:lang="en" ttp:timeBase="media">
              <body>
                <div>
                  <p begin="0s" end="2s" style="s1" region="r1" ttm:agent="v1">
                    <span begin="0s" end="1s" tts:color="red" ttm:role="x-translation" xml:lang="zh">Text</span>
                  </p>
                </div>
              </body>
            </tt>
        """.trimIndent()

        val document = TtmlDocument.parse(source)

        assertEquals(source, document.source)
        assertEquals("media", document.rootAttributes[TimedTextAttribute(TTP_NAMESPACE, "timeBase")])
        assertFalse(TimedTextAttribute(XML_NAMESPACE, "lang") in document.rootAttributes)

        val line = document.lines.single()
        assertEquals("s1", line.attributes[TimedTextAttribute("", "style")])
        assertEquals("r1", line.attributes[TimedTextAttribute("", "region")])
        assertEquals("v1", line.ttml?.agentId)
        assertFalse(TimedTextAttribute(TTM_NAMESPACE, "agent") in line.attributes)
        assertFalse(TimedTextAttribute("", "begin") in line.attributes)
        assertFalse(TimedTextAttribute(XML_NAMESPACE, "lang") in line.attributes)

        val span = line.spans.single()
        assertEquals("red", span.attributes[TimedTextAttribute(TTS_NAMESPACE, "color")])
        assertEquals("x-translation", span.ttml?.role)
        assertFalse(TimedTextAttribute(TTM_NAMESPACE, "role") in span.attributes)
        assertEquals("zh", span.attributes[TimedTextAttribute(XML_NAMESPACE, "lang")])
    }

    @Test
    fun parsesTtmlMetadataAndAgents() {
        val source = """
            <tt xmlns="$TTML_NAMESPACE" xmlns:ttm="$TTM_NAMESPACE" xml:lang="en">
              <head>
                <metadata>
                  <ttm:title>Song Title</ttm:title>
                  <ttm:desc>Description</ttm:desc>
                  <ttm:copyright>Copyright</ttm:copyright>
                  <ttm:agent type="person" xml:id="v1">
                    <ttm:name type="full">Alice</ttm:name>
                  </ttm:agent>
                  <ttm:agent type="group" xml:id="v1000">
                    <ttm:name>Choir</ttm:name>
                  </ttm:agent>
                </metadata>
              </head>
              <body>
                <div>
                  <p begin="0s" end="1s" ttm:agent="v1" ttm:role="dialog">Line</p>
                </div>
              </body>
            </tt>
        """.trimIndent()

        val document = TtmlDocument.parse(source)

        assertEquals("Song Title", document.metadata.title)
        assertEquals("Description", document.metadata.description)
        assertEquals("Copyright", document.metadata.copyright)
        assertEquals(2, document.metadata.agents.size)
        assertEquals("v1", document.metadata.agents[0].id)
        assertEquals("person", document.metadata.agents[0].type)
        assertEquals(listOf("Alice"), document.metadata.agents[0].names)
        assertEquals("v1000", document.metadata.agents[1].id)
        assertEquals(listOf("Choir"), document.metadata.agents[1].names)

        val line = document.lines.single()
        assertEquals("v1", line.ttml?.agentId)
        assertEquals("dialog", line.ttml?.role)
    }

    @Test
    fun createsSpansForUntimedRoleSpans() {
        val line = parseBody(
            "<p begin=\"1s\" end=\"3s\">" +
                "<span ttm:role=\"x-translation\" xml:lang=\"zh\">translated</span>" +
                "</p>",
        ).lines.single()

        assertEquals("translated", line.text)
        val span = line.spans.single()
        assertEquals(1_000L, span.beginMs)
        assertEquals(3_000L, span.endMs)
        assertEquals("translated", span.text)
        assertEquals("x-translation", span.ttml?.role)
        assertEquals("zh", span.attributes[TimedTextAttribute(XML_NAMESPACE, "lang")])
    }

    @Test
    fun keepsAppleAuxiliaryTracksOutOfMainTextWhenEnabled() {
        val source = """
            <tt xmlns="$TTML_NAMESPACE" xmlns:ttm="$TTM_NAMESPACE">
              <body>
                <div>
                  <p begin="0s" end="3s"><span begin="0s" end="1s">Main</span><span ttm:role="x-translation" xml:lang="zh">translated</span><span ttm:role="x-bg">bg</span></p>
                </div>
              </body>
            </tt>
        """.trimIndent()

        assertEquals("Maintranslatedbg", TtmlDocument.parse(source).lines.single().text)

        val line = TtmlDocument.parse(source, TtmlParseOptions(appleExtensions = true)).lines.single()

        assertEquals("Main", line.text)
        assertEquals(listOf("x-translation", "x-bg"), line.spans.drop(1).map { it.ttml?.role })
        assertEquals("translated", line.spans[1].text)
        assertEquals("bg", line.spans[2].text)
    }

    @Test
    fun parsesAppleSidecarWhenEnabled() {
        val source = """
            <tt xmlns="$TTML_NAMESPACE" xmlns:ttm="$TTM_NAMESPACE" xmlns:itunes="$ITUNES_NAMESPACE">
              <head>
                <iTunesMetadata xmlns="$ITUNES_NAMESPACE">
                  <translations>
                    <translation xml:lang="zh-CN"><text for="L1">translated</text></translation>
                  </translations>
                  <transliterations>
                    <transliteration xml:lang="ja-Latn"><text for="L1">romaji</text></transliteration>
                  </transliterations>
                </iTunesMetadata>
              </head>
              <body>
                <div>
                  <p begin="0s" end="1s" itunes:key="L1">Line</p>
                </div>
              </body>
            </tt>
        """.trimIndent()

        val plain = TtmlDocument.parse(source)
        assertEquals("L1", plain.lines.single().id)
        assertNull(plain.apple)

        val apple = TtmlDocument.parse(source, TtmlParseOptions(appleExtensions = true))
        val line = apple.lines.single()

        assertEquals("L1", line.id)
        assertFalse(TimedTextAttribute(ITUNES_NAMESPACE, "key") in line.attributes)
        assertEquals(listOf(TtmlTextTrack("zh-CN", "translated")), apple.apple?.translations?.get("L1"))
        assertEquals(listOf(TtmlTextTrack("ja-Latn", "romaji")), apple.apple?.transliterations?.get("L1"))
    }

    @Test
    fun normalizesWhitespaceByDefault() {
        val line = parseBody("<p begin=\"0s\" end=\"1s\">  one   two  </p>").lines.single()

        assertEquals("one two", line.text)
    }

    @Test
    fun normalizesPrettyPrintedSpans() {
        val line = parseBody(
            """
            <p begin="0s" end="2s">
              <span begin="0s" end="1s">Hello</span>
              <span begin="1s" end="2s">world</span>
            </p>
            """.trimIndent(),
        ).lines.single()

        assertEquals("Hello world", line.text)
        assertEquals(listOf("Hello", "world"), line.spans.map { it.text })
    }

    @Test
    fun preservesWhitespaceWhenRequested() {
        val document = TtmlDocument.parse(
            "<tt xmlns=\"$TTML_NAMESPACE\"><body xml:space=\"preserve\"><div>" +
                "<p begin=\"0s\" end=\"1s\">  one   two  </p>" +
                "</div></body></tt>",
        )

        assertEquals("  one   two  ", document.lines.single().text)
    }

    @Test
    fun supportsFrameClockTime() {
        val line = TtmlDocument.parse(
            "<tt xmlns=\"$TTML_NAMESPACE\" xmlns:ttp=\"$TTP_NAMESPACE\" ttp:frameRate=\"25\">" +
                "<body><div><p begin=\"00:00:01:12\" end=\"00:00:02:00\">Line</p></div></body></tt>",
        ).lines.single()

        assertEquals(1_480L, line.beginMs)
        assertEquals(2_000L, line.endMs)
    }

    @Test
    fun usesDefaultFrameRateWhenUnspecified() {
        val line = TtmlDocument.parse(
            "<tt xmlns=\"$TTML_NAMESPACE\"><body><div>" +
                "<p begin=\"00:00:00:15\" end=\"00:00:01:00\">Line</p>" +
                "</div></body></tt>",
        ).lines.single()

        assertEquals(500L, line.beginMs)
    }

    @Test
    fun appliesFrameRateMultiplier() {
        val line = TtmlDocument.parse(
            "<tt xmlns=\"$TTML_NAMESPACE\" xmlns:ttp=\"$TTP_NAMESPACE\"" +
                " ttp:frameRate=\"30\" ttp:frameRateMultiplier=\"1000 1001\">" +
                "<body><div><p begin=\"00:00:01:30\" end=\"00:00:03:00\">Line</p></div></body></tt>",
        ).lines.single()

        assertEquals(2_001L, line.beginMs)
        assertEquals(3_000L, line.endMs)
    }

    @Test
    fun supportsSubFrames() {
        val line = TtmlDocument.parse(
            "<tt xmlns=\"$TTML_NAMESPACE\" xmlns:ttp=\"$TTP_NAMESPACE\"" +
                " ttp:frameRate=\"25\" ttp:subFrameRate=\"2\">" +
                "<body><div><p begin=\"00:00:01:12.1\" end=\"00:00:02:00\">Line</p></div></body></tt>",
        ).lines.single()

        assertEquals(1_500L, line.beginMs)
    }

    @Test
    fun supportsFrameAndTickOffsets() {
        val frames = TtmlDocument.parse(
            "<tt xmlns=\"$TTML_NAMESPACE\" xmlns:ttp=\"$TTP_NAMESPACE\" ttp:frameRate=\"25\">" +
                "<body><div><p begin=\"2f\" end=\"100f\">Line</p></div></body></tt>",
        ).lines.single()
        assertEquals(80L, frames.beginMs)
        assertEquals(4_000L, frames.endMs)

        val ticks = TtmlDocument.parse(
            "<tt xmlns=\"$TTML_NAMESPACE\" xmlns:ttp=\"$TTP_NAMESPACE\" ttp:tickRate=\"100\">" +
                "<body><div><p begin=\"150t\" end=\"250t\">Line</p></div></body></tt>",
        ).lines.single()
        assertEquals(1_500L, ticks.beginMs)
        assertEquals(2_500L, ticks.endMs)
    }

    @Test
    fun keepsNestedSpanTiming() {
        val line = parseBody(
            "<p begin=\"0s\" end=\"4s\">" +
                "<span begin=\"0s\" end=\"1s\">one </span>" +
                "<span begin=\"1s\" end=\"4s\">" +
                "<span begin=\"1s\" end=\"2s\">two </span>" +
                "<span begin=\"2s\" end=\"4s\">three</span>" +
                "</span></p>",
        ).lines.single()

        assertEquals("one two three", line.text)
        assertEquals(listOf("one ", "two ", "three"), line.spans.map { it.text })
        assertEquals(listOf(0L, 1_000L, 2_000L), line.spans.map { it.beginMs })
        assertEquals(listOf(1_000L, 2_000L, 4_000L), line.spans.map { it.endMs })
    }

    @Test
    fun inheritsRoleIntoTimedNestedSpans() {
        val source = """
            <tt xmlns="$TTML_NAMESPACE" xmlns:ttm="$TTM_NAMESPACE">
              <body>
                <div>
                  <p begin="0s" end="3s"><span begin="0s" end="1s">Main</span><span ttm:role="x-bg"><span begin="1s" end="2s">bg1 </span><span begin="2s" end="3s">bg2</span></span></p>
                </div>
              </body>
            </tt>
        """.trimIndent()

        val plain = TtmlDocument.parse(source).lines.single()
        assertEquals("Mainbg1 bg2", plain.text)
        assertEquals(listOf(null, "x-bg", "x-bg"), plain.spans.map { it.ttml?.role })

        val apple = TtmlDocument.parse(source, TtmlParseOptions(appleExtensions = true)).lines.single()
        assertEquals("Main", apple.text)
        assertEquals(listOf(null, "x-bg", "x-bg"), apple.spans.map { it.ttml?.role })
        assertEquals(listOf(0L, 1_000L, 2_000L), apple.spans.map { it.beginMs })
    }

    @Test
    fun clipsLinesToParentInterval() {
        val line = TtmlDocument.parse(
            "<tt xmlns=\"$TTML_NAMESPACE\"><body><div begin=\"1s\" end=\"2s\">" +
                "<p begin=\"0.5s\" end=\"3s\">Line</p>" +
                "</div></body></tt>",
        ).lines.single()

        assertEquals(1_000L, line.beginMs)
        assertEquals(2_000L, line.endMs)
    }

    @Test
    fun usesParentEndForImplicitLineEnd() {
        val line = TtmlDocument.parse(
            "<tt xmlns=\"$TTML_NAMESPACE\"><body><div begin=\"0s\" end=\"5s\">" +
                "<p begin=\"1s\">Line</p>" +
                "</div></body></tt>",
        ).lines.single()

        assertEquals(5_000L, line.endMs)
    }

    @Test
    fun usesNextContainerBeginForImplicitEnd() {
        val lines = TtmlDocument.parse(
            "<tt xmlns=\"$TTML_NAMESPACE\"><body>" +
                "<div><p begin=\"1s\">First</p></div>" +
                "<div begin=\"4s\"><p begin=\"4s\" end=\"5s\">Second</p></div>" +
                "</body></tt>",
        ).lines

        assertEquals(4_000L, lines[0].endMs)
        assertEquals(5_000L, lines[1].endMs)
    }

    @Test
    fun prefersEndOverDuration() {
        val line = parseBody("<p begin=\"1s\" end=\"3s\" dur=\"5s\">Line</p>").lines.single()

        assertEquals(3_000L, line.endMs)
    }

    @Test
    fun resolvesSyncbaseBeginAndEnd() {
        val lines = TtmlDocument.parse(
            "<tt xmlns=\"$TTML_NAMESPACE\"><body><div>" +
                "<p xml:id=\"a\" begin=\"1s\" end=\"2s\">A</p>" +
                "<p begin=\"a.end+1s\" end=\"a.end+3s\">B</p>" +
                "</div></body></tt>",
        ).lines

        assertEquals(1_000L, lines[0].beginMs)
        assertEquals(3_000L, lines[1].beginMs)
        assertEquals(5_000L, lines[1].endMs)
    }

    @Test
    fun handlesSyncbaseCyclesWithoutHanging() {
        val document = TtmlDocument.parse(
            "<tt xmlns=\"$TTML_NAMESPACE\"><body><div>" +
                "<p xml:id=\"a\" begin=\"b.begin\" end=\"1s\">A</p>" +
                "<p xml:id=\"b\" begin=\"a.begin\" end=\"1s\">B</p>" +
                "</div></body></tt>",
        )

        assertEquals(2, document.lines.size)
        assertTrue(document.lines.all { it.beginMs >= 0 })
    }

    @Test
    fun parsesAppleTimingAndSongPartWhenEnabled() {
        val source = """
            <tt xmlns="$TTML_NAMESPACE" xmlns:itunes="$ITUNES_NAMESPACE" itunes:timing="Word">
              <body>
                <div itunes:song-part="Chorus">
                  <p begin="0s" end="1s">Line</p>
                </div>
                <div itunes:songPart="Verse">
                  <p begin="1s" end="2s">Next</p>
                </div>
              </body>
            </tt>
        """.trimIndent()

        val plain = TtmlDocument.parse(source)
        assertNull(plain.apple?.timingMode)
        assertTrue(plain.lines.all { it.ttml?.songPart == null })
        assertEquals("Word", plain.rootAttributes[TimedTextAttribute(ITUNES_NAMESPACE, "timing")])

        val apple = TtmlDocument.parse(source, TtmlParseOptions(appleExtensions = true))
        assertEquals("Word", apple.apple?.timingMode)
        assertEquals(listOf("Chorus", "Verse"), apple.lines.map { it.ttml?.songPart })
        assertFalse(TimedTextAttribute(ITUNES_NAMESPACE, "timing") in apple.rootAttributes)
    }

    @Test
    fun exposesDocumentDuration() {
        val document = TtmlDocument.parse(
            "<tt xmlns=\"$TTML_NAMESPACE\"><body end=\"10s\"><div>" +
                "<p begin=\"1s\" end=\"2s\">Line</p>" +
                "</div></body></tt>",
        )

        assertEquals(10_000L, document.durationMs)
    }

    @Test
    fun fallsBackToLastLineEndForDuration() {
        val document = TtmlDocument.parse(
            "<tt xmlns=\"$TTML_NAMESPACE\"><body><div>" +
                "<p begin=\"1s\" end=\"2s\">Line</p>" +
                "</div></body></tt>",
        )

        assertEquals(2_000L, document.durationMs)
    }

    @Test
    fun formatHandlerRecognizesTtml() {
        assertTrue(TtmlFormat.matches("<tt xmlns=\"$TTML_NAMESPACE\"></tt>"))
        assertFalse(TtmlFormat.matches("[00:01.00]Line"))
    }

    @Test
    fun detectsExtensionsStructurally() {
        val document = TtmlDocument.parse(
            """
            <tt xmlns="$TTML_NAMESPACE" xmlns:ttm="$TTM_NAMESPACE"
                xmlns:itunes="$ITUNES_NAMESPACE" itunes:timing="Word">
              <head>
                <iTunesMetadata xmlns="$ITUNES_NAMESPACE">
                  <translations><translation xml:lang="zh"><text for="L1">x</text></translation></translations>
                </iTunesMetadata>
              </head>
              <body>
                <div itunes:song-part="Chorus">
                  <p begin="0s" end="1s" itunes:key="L1"><span ttm:role="x-bg">bg</span></p>
                </div>
              </body>
            </tt>
            """.trimIndent(),
        )

        assertEquals(
            setOf(
                TtmlExtensions.APPLE_AUXILIARY_TRACKS,
                TtmlExtensions.APPLE_SIDECAR_TRANSLATIONS,
                TtmlExtensions.APPLE_TIMING_MODE,
                TtmlExtensions.APPLE_SONG_PARTS,
            ),
            document.extensions,
        )
    }

    @Test
    fun formatHandlerParsesWithOptions() {
        val document = TtmlFormat.parse(
            "<tt xmlns=\"$TTML_NAMESPACE\" xmlns:itunes=\"$ITUNES_NAMESPACE\" itunes:timing=\"Word\">" +
                "<body><div><p begin=\"0s\" end=\"1s\">Line</p></div></body></tt>",
            TtmlParseOptions(appleExtensions = true),
        )

        assertEquals("Word", document.apple?.timingMode)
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
        "<tt xmlns=\"$TTML_NAMESPACE\" xmlns:ttm=\"$TTM_NAMESPACE\"><body><div>$body</div></body></tt>",
    )

    private companion object {
        const val TTML_NAMESPACE = "http://www.w3.org/ns/ttml"
        const val TTM_NAMESPACE = "http://www.w3.org/ns/ttml#metadata"
        const val TTP_NAMESPACE = "http://www.w3.org/ns/ttml#parameter"
        const val TTS_NAMESPACE = "http://www.w3.org/ns/ttml#styling"
        const val ITUNES_NAMESPACE = "http://music.apple.com/lyric-ttml-internal"
        const val XML_NAMESPACE = "http://www.w3.org/XML/1998/namespace"
    }
}
