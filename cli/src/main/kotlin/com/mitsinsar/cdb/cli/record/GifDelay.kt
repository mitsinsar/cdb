package com.mitsinsar.cdb.cli.record

import kotlin.math.max

internal const val GIF_MIN_DELAY_CS = 2
private const val MILLIS_PER_CENTISECOND = 10L
private const val HALF_CENTISECOND_MS = 5L

internal fun gifDelayOf(durationMs: Long): Int {
    val centiseconds = (durationMs + HALF_CENTISECOND_MS) / MILLIS_PER_CENTISECOND
    return max(GIF_MIN_DELAY_CS, centiseconds.toInt())
}
