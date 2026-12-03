package com.mitsinsar.cdb.agent.server

import java.io.BufferedInputStream
import java.io.IOException
import java.net.Socket
import java.net.SocketTimeoutException

private const val PROBE_TIMEOUT_MS = 1
private const val PROBE_BYTES = 1

internal class SocketClientLink(
    private val socket: Socket,
    private val input: BufferedInputStream,
    private val idleTimeoutMs: Int,
) : ClientLink {
    @Volatile
    var hasSeenDisconnect: Boolean = false
        private set

    override fun hasDisconnected(): Boolean {
        val isDisconnected = probeDisconnect()
        if (isDisconnected) hasSeenDisconnect = true
        return isDisconnected
    }

    private fun probeDisconnect(): Boolean =
        try {
            input.available() == 0 && hasReachedEndOfStream()
        } catch (ignoredBrokenConnection: IOException) {
            true
        }

    // Peeks one byte under a mark, so a request the client already sent stays unread for the line reader.
    private fun hasReachedEndOfStream(): Boolean {
        socket.soTimeout = PROBE_TIMEOUT_MS
        input.mark(PROBE_BYTES)
        try {
            return input.read() == END_OF_STREAM
        } catch (ignoredStillConnected: SocketTimeoutException) {
            return false
        } finally {
            input.reset()
            socket.soTimeout = idleTimeoutMs
        }
    }
}
