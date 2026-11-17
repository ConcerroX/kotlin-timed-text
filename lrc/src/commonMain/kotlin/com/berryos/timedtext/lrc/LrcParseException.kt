package com.berryos.timedtext.lrc

/** Thrown by [LrcDocument.parse] when [LrcParseOptions.strict] is enabled and a line cannot be parsed. */
public class LrcParseException(
    public val lineNumber: Int,
    public val line: String,
) : Exception("Invalid LRC line $lineNumber: $line")
