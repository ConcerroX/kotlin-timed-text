package com.berryos.timedtext.formats

/** A format extension detected in a timed text file. */
public enum class TimedTextExtension {
    /** LRC A2 inline word timestamps. */
    LRC_ENHANCED,

    /** Apple `x-translation`, `x-roman` or `x-bg` role spans. */
    TTML_APPLE_AUXILIARY_TRACKS,

    /** Apple `iTunesMetadata` sidecar translations or transliterations. */
    TTML_APPLE_SIDECAR_TRANSLATIONS,

    /** Apple `itunes:timing` mode attribute. */
    TTML_APPLE_TIMING_MODE,

    /** Apple `itunes:song-part` section attributes. */
    TTML_APPLE_SONG_PARTS,
}
