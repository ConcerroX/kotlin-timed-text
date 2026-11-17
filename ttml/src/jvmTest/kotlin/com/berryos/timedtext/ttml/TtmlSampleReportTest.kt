package com.berryos.timedtext.ttml

import java.io.File
import kotlin.test.Test

class TtmlSampleReportTest {
    @Test
    fun writesCompatibilityReport() {
        val directory = System.getenv("TTML_SAMPLE_DIR")?.let(::File) ?: return
        if (!directory.isDirectory) return

        val files = directory.walkTopDown()
            .filter { it.isFile && it.extension.equals("ttml", ignoreCase = true) }
            .toList()

        var parsed = 0
        var totalLines = 0
        var linesWithSpans = 0
        var documentsWithSpans = 0
        var blankLines = 0
        var linesWithNewline = 0
        var linesWithPadding = 0
        var linesWithoutEnd = 0
        var documentsWithXmlSpace = 0
        var documentsWithRoles = 0
        var documentsWithTranslations = 0
        var documentsWithTransliterations = 0
        var translationTracks = 0
        var transliterationTracks = 0
        var linesWithId = 0
        var documentsWithTimingMode = 0
        var linesWithSongPart = 0
        var maxSourceLength = 0L
        val failures = mutableListOf<String>()
        val roleExamples = mutableListOf<String>()

        files.forEach { file ->
            val source = file.readText()
            maxSourceLength = maxOf(maxSourceLength, source.length.toLong())
            if (source.contains("xml:space")) documentsWithXmlSpace++
            val roles = ROLE_MARKERS.filter { source.contains(it) }
            if (roles.isNotEmpty()) {
                documentsWithRoles++
                if (roleExamples.size < 10) {
                    roleExamples += "${file.relativeTo(directory)} -> ${roles.joinToString()}"
                }
            }

            val document = try {
                TtmlDocument.parse(source)
            } catch (exception: Exception) {
                failures += "${file.relativeTo(directory)} :: ${exception.javaClass.simpleName}: ${exception.message}"
                return@forEach
            }

            parsed++
            totalLines += document.lines.size
            if (document.lines.any { it.spans.isNotEmpty() }) documentsWithSpans++
            linesWithSpans += document.lines.count { it.spans.isNotEmpty() }
            blankLines += document.lines.count { it.text.isBlank() }
            linesWithNewline += document.lines.count { '\n' in it.text }
            linesWithPadding += document.lines.count { it.text != it.text.trim() }
            linesWithoutEnd += document.lines.count { it.endMs == null }

            val apple = TtmlDocument.parse(source, TtmlParseOptions(appleExtensions = true))
            val appleExtensions = apple.apple
            val translations = appleExtensions?.translations.orEmpty()
            val transliterations = appleExtensions?.transliterations.orEmpty()
            if (translations.isNotEmpty()) {
                documentsWithTranslations++
                translationTracks += translations.values.sumOf { it.size }
            }
            if (transliterations.isNotEmpty()) {
                documentsWithTransliterations++
                transliterationTracks += transliterations.values.sumOf { it.size }
            }
            linesWithId += apple.lines.count { it.id != null }
            if (appleExtensions?.timingMode != null) documentsWithTimingMode++
            linesWithSongPart += apple.lines.count { it.extensions.apple?.songPart != null }
        }

        val report = buildString {
            appendLine("TTML compatibility report")
            appendLine("directory: ${directory.absolutePath}")
            appendLine("files: ${files.size}, parsed: $parsed, failed: ${failures.size}")
            appendLine("lines: $totalLines")
            appendLine("documents with word spans: $documentsWithSpans, lines with spans: $linesWithSpans")
            appendLine("blank lines: $blankLines")
            appendLine("lines containing newline: $linesWithNewline")
            appendLine("lines with leading/trailing whitespace: $linesWithPadding")
            appendLine("lines without derived end: $linesWithoutEnd")
            appendLine("documents using xml:space: $documentsWithXmlSpace")
            appendLine("documents using x-bg/x-roman/x-translation: $documentsWithRoles")
            appendLine("lines with a source id: $linesWithId")
            appendLine("documents with sidecar translations: $documentsWithTranslations, tracks: $translationTracks")
            appendLine("documents with sidecar transliterations: $documentsWithTransliterations, tracks: $transliterationTracks")
            appendLine("documents with itunes:timing: $documentsWithTimingMode, lines with itunes:song-part: $linesWithSongPart")
            appendLine("largest source: $maxSourceLength chars")
            if (failures.isNotEmpty()) {
                appendLine()
                appendLine("failures (first 20):")
                failures.take(20).forEach { appendLine("- $it") }
            }
            if (roleExamples.isNotEmpty()) {
                appendLine()
                appendLine("role examples:")
                roleExamples.forEach { appendLine("- $it") }
            }
        }

        File("build/sample-report-ttml.txt").apply { parentFile.mkdirs() }.writeText(report)
        println(report)
        check(parsed > 0) { "No TTML samples were parsed" }
    }

    private companion object {
        val ROLE_MARKERS = listOf("x-translation", "x-roman", "x-bg")
    }
}
