package com.berryos.timedtext.formats

import com.berryos.timedtext.TimedTextExtension
import com.berryos.timedtext.TimedTextFormat
import com.berryos.timedtext.lrc.LrcDocument
import com.berryos.timedtext.lrc.LrcParseOptions
import com.berryos.timedtext.ttml.TtmlDocument
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertNull
import kotlin.test.assertTrue

class TimedTextTest {
    @Test
    fun detectsAndParsesLrc() {
        val text = TimedTextFormats.parse("[ti:Song]\n[00:01.00]Line")

        assertIs<LrcDocument>(text)
        assertEquals(TimedTextFormat.LRC, text.format)
        assertTrue(text.extensions.isEmpty())
        assertEquals("Song", text.metadata.title)
    }

    @Test
    fun reportsLrcEnhancedExtension() {
        val text = TimedTextFormats.parse("[00:01.00]<00:02.00>Hello")

        assertIs<LrcDocument>(text)
        assertEquals(setOf(TimedTextExtension.LRC_ENHANCED), text.extensions)
    }

    @Test
    fun detectsAndParsesTtmlWithExtensions() {
        val text = TimedTextFormats.parse(APPLE_TTML)

        assertIs<TtmlDocument>(text)
        assertEquals(TimedTextFormat.TTML, text.format)
        assertEquals(
            setOf(
                TimedTextExtension.TTML_APPLE_AUXILIARY_TRACKS,
                TimedTextExtension.TTML_APPLE_SIDECAR_TRANSLATIONS,
                TimedTextExtension.TTML_APPLE_TIMING_MODE,
                TimedTextExtension.TTML_APPLE_SONG_PARTS,
            ),
            text.extensions,
        )
    }

    @Test
    fun passesFormatOptionsThrough() {
        val text = TimedTextFormats.parse(
            "[00:01.00]<00:02.00>Hello",
            TimedTextParseOptions(lrc = LrcParseOptions(enhanced = true)),
        )

        assertIs<LrcDocument>(text)
        assertEquals(1, text.lines.single().spans.size)
    }

    @Test
    fun returnsNullForPlainText() {
        assertNull(TimedTextFormats.parse("just some text"))
        assertNull(TimedTextFormats.detect("just some text"))
    }

    @Test
    fun detectsFormatWithoutParsing() {
        assertEquals(TimedTextFormat.LRC, TimedTextFormats.detect("[00:01.00]Line"))
        assertEquals(TimedTextFormat.TTML, TimedTextFormats.detect(APPLE_TTML))
    }

    private companion object {
        val APPLE_TTML = """
            <tt xmlns="http://www.w3.org/ns/ttml"
                xmlns:ttm="http://www.w3.org/ns/ttml#metadata"
                xmlns:itunes="http://music.apple.com/lyric-ttml-internal"
                itunes:timing="Word">
              <head>
                <iTunesMetadata xmlns="http://music.apple.com/lyric-ttml-internal">
                  <translations>
                    <translation xml:lang="zh"><text for="L1">translated</text></translation>
                  </translations>
                </iTunesMetadata>
              </head>
              <body>
                <div itunes:song-part="Chorus">
                  <p begin="0s" end="1s" itunes:key="L1"><span ttm:role="x-bg" begin="0s" end="1s">Backing</span></p>
                </div>
              </body>
            </tt>
        """.trimIndent()
    }
}
