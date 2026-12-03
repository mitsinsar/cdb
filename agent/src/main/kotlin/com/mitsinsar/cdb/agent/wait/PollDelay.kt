package com.mitsinsar.cdb.agent.wait

import kotlin.math.max
import kotlin.math.roundToLong

internal const val MAX_WAIT_EDT_SHARE = 0.2
private val EDT_SHARE_FACTOR = ((1 / MAX_WAIT_EDT_SHARE) - 1).roundToLong()

internal fun nextPollDelayNanos(
    pollNanos: Long,
    lastEdtNanos: Long,
): Long = max(pollNanos, lastEdtNanos * EDT_SHARE_FACTOR)
