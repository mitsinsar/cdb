package com.mitsinsar.cdb.agent.input

import com.mitsinsar.cdb.agent.server.ClientLink

internal const val HOLD_SLICE_MS = 50L

internal sealed interface ConnectedSleep {
    data object Slept : ConnectedSleep

    data object ClientLeft : ConnectedSleep
}

internal fun sleepWhileConnected(
    durationMs: Long,
    client: ClientLink,
    sleepMillis: (Long) -> Unit,
): ConnectedSleep {
    var remainingMs = durationMs
    while (remainingMs > 0) {
        if (client.hasDisconnected()) return ConnectedSleep.ClientLeft
        val sliceMs = minOf(remainingMs, HOLD_SLICE_MS)
        sleepMillis(sliceMs)
        remainingMs -= sliceMs
    }
    return ConnectedSleep.Slept
}
