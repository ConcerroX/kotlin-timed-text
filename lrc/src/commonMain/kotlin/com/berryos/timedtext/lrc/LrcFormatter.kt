package com.berryos.timedtext.lrc

import com.berryos.timedtext.TimedTextLine

internal fun formatLrc(document: LrcDocument, options: LrcFormatOptions): String {
    val output = StringBuilder()
    document.metadata.tags.forEach { (key, values) ->
        values.forEach { value -> output.appendTag(key, value) }
    }
    document.lines.sortedBy(TimedTextLine::beginMs).forEach { line ->
        output.append('[').append(formatTimestamp(line.beginMs)).append(']')
        if (options.enhanced) output.appendEnhancedText(line) else output.append(line.text)
        output.append('\n')
    }
    return output.toString()
}

private fun StringBuilder.appendTag(key: String, value: String) {
    append('[').append(key).append(':').append(value).append("]\n")
}

private fun StringBuilder.appendEnhancedText(line: TimedTextLine) {
    val spans = line.spans
    if (spans.isEmpty()) {
        append(line.text)
        return
    }

    val timed = spans.joinToString(separator = "") { it.text }
    if (timed.isEmpty() || !line.text.endsWith(timed)) {
        append(line.text)
        return
    }

    append(line.text.dropLast(timed.length))
    spans.forEach { span ->
        append('<').append(formatTimestamp(span.beginMs)).append('>').append(span.text)
    }
}

private fun formatTimestamp(timeMs: Long): String {
    val time = timeMs.coerceAtLeast(0)
    val minutes = time / 60_000
    val seconds = time / 1_000 % 60
    val millis = time % 1_000
    val fraction = if (millis % 10 == 0L) pad(millis / 10, 2) else pad(millis, 3)
    return "${pad(minutes, 2)}:${pad(seconds, 2)}.$fraction"
}

private fun pad(value: Long, width: Int): String = value.toString().padStart(width, '0')
