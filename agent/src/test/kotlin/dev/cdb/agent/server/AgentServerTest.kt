package dev.cdb.agent.server

import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test
import java.net.InetAddress
import java.net.Socket

private const val SHORT_IDLE_TIMEOUT_MS = 100
private const val CLIENT_READ_TIMEOUT_MS = 10_000
private const val END_OF_STREAM = -1

class AgentServerTest {
    private val dispatcher = RequestDispatcher("token", emptyMap())
    private val openResources = mutableListOf<AutoCloseable>()

    @AfterEach
    fun closeOpenResources() {
        openResources.reversed().forEach { resource -> resource.close() }
    }

    @Test
    fun `closes a connection that stays idle past the timeout`() {
        val server = startServer(ConnectionHandler(dispatcher, SHORT_IDLE_TIMEOUT_MS))
        val client = connect(server)

        val firstRead = client.getInputStream().read()

        assertEquals(END_OF_STREAM, firstRead)
    }

    @Test
    fun `closes connections beyond the pending limit`() {
        val server = startServer(ConnectionHandler(dispatcher))
        repeat(WORKER_POOL_SIZE + PENDING_CONNECTION_LIMIT) { connect(server) }
        val extraClient = connect(server)

        val firstRead = extraClient.getInputStream().read()

        assertEquals(END_OF_STREAM, firstRead)
    }

    private fun startServer(connectionHandler: ConnectionHandler): AgentServer {
        val server = AgentServer.bind(connectionHandler).also(openResources::add)
        server.startAccepting()
        return server
    }

    private fun connect(server: AgentServer): Socket =
        Socket(InetAddress.getLoopbackAddress(), server.port)
            .apply { soTimeout = CLIENT_READ_TIMEOUT_MS }
            .also(openResources::add)
}
