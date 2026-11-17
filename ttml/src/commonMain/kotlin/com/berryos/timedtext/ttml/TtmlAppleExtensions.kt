package com.berryos.timedtext.ttml

/** Apple Music lyric extensions parsed when `appleExtensions` is enabled. */
public data class TtmlAppleExtensions(
    /** `itunes:timing` value (`Word` or `Line`). */
    public val timingMode: String? = null,
    /** `iTunesMetadata` translations keyed by line id (`itunes:key`). */
    public val translations: Map<String, List<TtmlTextTrack>> = emptyMap(),
    /** `iTunesMetadata` transliterations keyed by line id (`itunes:key`). */
    public val transliterations: Map<String, List<TtmlTextTrack>> = emptyMap(),
)
