package com.berryos.timedtext.lrc

import java.io.File
import kotlin.test.Test

class LrcSampleReportTest {
    @Test
    fun writesCompatibilityReport() {
        val directory = System.getenv("LRC_SAMPLE_DIR")?.let(::File) ?: return
        if (!directory.isDirectory) return

        val files = directory.walkTopDown()
            .filter { it.isFile && it.extension.equals("lrc", ignoreCase = true) }
            .toList()

        val report = buildString {
            appendLine("LRC compatibility report")
            appendLine("directory: ${directory.absolutePath}")
            appendLine("files: ${files.size}")
            files.sortedBy { it.name }.forEach { file ->
                val source = file.readText()
                val standard = LrcDocument.parse(source)
                val enhanced = LrcDocument.parse(source, LrcParseOptions(enhanced = true))
                val lines = if (enhanced.lines.size > standard.lines.size) enhanced.lines else standard.lines
                appendLine()
                appendLine("${file.name}: lines=${standard.lines.size}, spans=${enhanced.lines.sumOf { it.spans.size }}")
                appendLine("  metadata keys: ${standard.metadata.tags.keys.joinToString()}")
                appendLine("  offset: ${standard.offsetMs}")
                appendLine("  blank lines: ${standard.lines.count { it.text.isBlank() }}")
                appendLine("  padded lines: ${standard.lines.count { it.text != it.text.trim() }}")
                appendLine("  lines with literal square timestamps: ${standard.lines.count { SQUARE_TIMESTAMP.containsMatchIn(it.text) }}")
                appendLine("  lines with literal angle timestamps: ${standard.lines.count { ANGLE_TIMESTAMP.containsMatchIn(it.text) }}")
                appendLine("  first lines: ${lines.take(3).joinToString(" | ") { "${it.beginMs}:${it.text}" }}")
            }
        }

        File("build/sample-report-lrc.txt").apply { parentFile.mkdirs() }.writeText(report)
        println(report)
        check(files.isNotEmpty()) { "No LRC samples were found" }
    }

    private companion object {
        val SQUARE_TIMESTAMP = Regex("\\[\\d{1,3}:\\d{1,2}")
        val ANGLE_TIMESTAMP = Regex("<\\d{1,3}:\\d{1,2}")
    }
}
