package com.mitsinsar.cdb.client.connection

import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertThrows
import java.net.InetAddress
import java.net.ServerSocket
import java.net.SocketException
import java.nio.charset.StandardCharsets

private const val READ_TIMEOUT_MS = 10_000L
private const val ANSWER_LINE = "answer"

class AgentConnectionTest {
    private val agent = ServerSocket(0, 1, InetAddress.getLoopbackAddress())

    @AfterEach
    fun closeAgent() {
        agent.close()
    }

    @Test
    fun `reads the agent's answer line`() {
        val connection = AgentConnection.open(agent.localPort)

        val answer = connection.use { opened -> answerOne(opened) }

        assertEquals(ANSWER_LINE, answer)
    }

    @Test
    fun `resets the connection on close so its local port is not left waiting`() {
        val connection = AgentConnection.open(agent.localPort)
        val agentSide = agent.accept().apply { soTimeout = READ_TIMEOUT_MS.toInt() }

        connection.close()

        agentSide.use { socket -> assertThrows<SocketException> { socket.getInputStream().read() } }
    }

    private fun answerOne(connection: AgentConnection): String? {
        val agentSide = agent.accept()
        agentSide.getOutputStream().write("$ANSWER_LINE\n".toByteArray(StandardCharsets.UTF_8))
        return agentSide.use { connection.exchange("request", READ_TIMEOUT_MS) }
    }
}
