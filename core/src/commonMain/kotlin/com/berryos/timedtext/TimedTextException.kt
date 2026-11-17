package com.berryos.timedtext

/** Base type for errors raised by timed text parsers. */
public open class TimedTextException(
    message: String,
    cause: Throwable? = null,
) : Exception(message, cause)
