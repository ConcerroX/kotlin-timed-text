package com.berryos.timedtext.lrc

internal val LRC_TIME_TAG = Regex("\\[(\\d{1,5}):(\\d{1,2})(?:[.:](\\d{1,3}))?\\]")
internal val LRC_ID_TAG = Regex("\\[([A-Za-z][A-Za-z0-9_-]*):(.*)\\]")
internal val LRC_WORD_TAG = Regex("<(\\d{1,5}):(\\d{1,2})(?:[.:](\\d{1,3}))?>")
