package com.mitsinsar.cdb.agent.server

import com.mitsinsar.cdb.agent.awaitCondition
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import java.io.BufferedInputStream
import java.net.InetAddress
import java.net.ServerSocket
import java.net.Socket

private const val IDLE_TIMEOUT_MS = 5_000
private const val ANY_FREE_PORT = 0
private const val ACCEPT_BACKLOG = 1
private const val PENDING_REQUEST = "{\"id\":1}"
private const val MAX_LINE_BYTES = 1_024

class SocketClientLinkTest {
    private val serverSocket = ServerSocket(ANY_FREE_PORT, ACCEPT_BACKLOG, InetAddress.getLoopbackAddress())
    private val client = Socket(InetAddress.getLoopbackAddress(), serverSocket.localPort)
    private val agentSide = serverSocket.accept()
    private val input = BufferedInputStream(agentSide.getInputStream())
    private val link = SocketClientLink(agentSide, input, IDLE_TIMEOUT_MS)

    @AfterEach
    fun closeSockets() {
        listOf(client, agentSide, serverSocket).forEach(AutoCloseable::close)
    }

    @Test
    fun `reports a disconnect when the client closes the connection`() {
        client.close()

        assertTrue(awaitCondition(link::hasDisconnected), "The closed client still counts as connected")
    }

    @Test
    fun `reports the client connected while it keeps the connection open`() {
        val hasDisconnected = link.hasDisconnected()

        assertFalse(hasDisconnected)
    }

    @Test
    fun `keeps a request the client already sent for the line reader`() {
        client.getOutputStream().write("$PENDING_REQUEST\n".toByteArray())
        awaitCondition { input.available() > 0 }

        link.hasDisconnected()

        assertEquals(LineRead.Line(PENDING_REQUEST), BoundedLineReader(input, MAX_LINE_BYTES).readLine())
    }

    @Test
    fun `restores the idle timeout after probing`() {
        link.hasDisconnected()

        assertEquals(IDLE_TIMEOUT_MS, agentSide.soTimeout)
    }
}
