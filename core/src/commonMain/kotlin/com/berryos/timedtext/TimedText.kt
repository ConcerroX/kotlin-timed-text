package com.berryos.timedtext

/**
 * A parsed timed text file.
 *
 * Implementations are open: format modules provide their own documents, and the
 * base type does not enumerate them. Use [format] for a format identifier and
 * the concrete type for format-specific metadata.
 */
public interface TimedText {
    public val format: TimedTextFormat
    public val extensions: Set<TimedTextExtension>
    public val document: TimedTextDocument
    public val lines: List<TimedTextLine> get() = document.lines

    public fun lineAt(timeMs: Long): TimedTextLine? = document.lineAt(timeMs)

    public fun spanAt(timeMs: Long): TimedTextSpan? = document.spanAt(timeMs)
}
