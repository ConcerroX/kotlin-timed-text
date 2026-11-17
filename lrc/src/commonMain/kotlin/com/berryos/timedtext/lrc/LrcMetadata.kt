package com.berryos.timedtext.lrc

/**
 * ID tags that appear before the lyric lines.
 *
 * Keys are lower-case. Every value is preserved, including repeated tags and
 * unknown keys, so [LrcDocument.toLrc] can round-trip extended files.
 */
public data class LrcMetadata(
    public val tags: Map<String, List<String>> = emptyMap(),
) {
    /** Song title (`ti`). */
    public val title: String? get() = first(TITLE)

    /** Lyrics artist (`ar`). */
    public val artist: String? get() = first(ARTIST)

    /** Album name (`al`). */
    public val album: String? get() = first(ALBUM)

    /** Song author (`au`). */
    public val author: String? get() = first(AUTHOR)

    /** Creator of the LRC file (`by`). */
    public val creator: String? get() = first(CREATOR)

    /** Lyric language (`la`). */
    public val language: String? get() = first(LANGUAGE)

    /** Song length as written in the file (`length`). */
    public val length: String? get() = first(LENGTH)

    /** Player or editor that created the file (`re`). */
    public val editor: String? get() = first(EDITOR)

    /** File format version (`ve`). */
    public val version: String? get() = first(VERSION)

    /**
     * Overall timestamp adjustment in milliseconds.
     *
     * A positive value makes lyrics appear sooner; [LrcDocument.lineAt] applies it.
     */
    public val offsetMs: Long
        get() = first(OFFSET)?.trim()?.let { value ->
            val normalized = if (value.startsWith("+")) value.substring(1) else value
            normalized.toLongOrNull()
        } ?: 0L

    /** Song length in milliseconds, or null when `length` is absent or malformed. */
    public val lengthMs: Long? get() = first(LENGTH)?.let(::parseLength)

    private fun first(key: String): String? = tags[key]?.firstOrNull()
}

private fun parseLength(value: String): Long? {
    val minutes = value.substringBefore(':').trim().toLongOrNull() ?: return null
    val rest = value.substringAfter(':', missingDelimiterValue = "")
    if (rest.isEmpty()) return null
    val seconds = rest.substringBefore('.').trim().toLongOrNull() ?: return null
    val fraction = rest.substringAfter('.', missingDelimiterValue = "")
    val millis = if (fraction.isEmpty()) {
        0L
    } else {
        fraction.take(3).padEnd(3, '0').toLongOrNull() ?: return null
    }
    return minutes * 60_000 + seconds * 1_000 + millis
}

private const val TITLE = "ti"
private const val ARTIST = "ar"
private const val ALBUM = "al"
private const val AUTHOR = "au"
private const val CREATOR = "by"
private const val LANGUAGE = "la"
private const val LENGTH = "length"
private const val EDITOR = "re"
private const val VERSION = "ve"
private const val OFFSET = "offset"
