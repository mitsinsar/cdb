package com.mitsinsar.cdb.agent.server

import com.mitsinsar.cdb.agent.awaitCondition
import com.mitsinsar.cdb.protocol.DecodeResult
import com.mitsinsar.cdb.protocol.ProtocolVersion
import com.mitsinsar.cdb.protocol.request.COMMAND_INFO
import com.mitsinsar.cdb.protocol.request.Command
import com.mitsinsar.cdb.protocol.request.Request
import com.mitsinsar.cdb.protocol.request.RequestCodec
import com.mitsinsar.cdb.protocol.response.AgentError
import com.mitsinsar.cdb.protocol.response.CommandResult
import com.mitsinsar.cdb.protocol.response.Response
import com.mitsinsar.cdb.protocol.response.Response.Outcome
import com.mitsinsar.cdb.protocol.response.ResponseCodec
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import java.io.ByteArrayOutputStream
import java.io.PrintStream
import java.net.InetAddress
import java.net.Socket
import java.net.SocketTimeoutException
import java.nio.charset.StandardCharsets

private const val SHORT_IDLE_TIMEOUT_MS = 100
private const val SHORT_WORKER_IDLE_TIMEOUT_MS = 100L
private const val CLIENT_READ_TIMEOUT_MS = 10_000
private const val SHORT_CLIENT_READ_TIMEOUT_MS = 300
private const val END_OF_STREAM = -1
private const val TOKEN = "token"

class AgentServerTest {
    private val dispatcher = RequestDispatcher(TOKEN, emptyMap())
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
    fun `lets its workers exit when no connection arrives for the worker idle timeout`() {
        val server = startServer(ConnectionHandler(dispatcher), SHORT_WORKER_IDLE_TIMEOUT_MS)
        val client = connect(server)
        client.getOutputStream().write(infoRequestLine())
        client.getInputStream().bufferedReader(StandardCharsets.UTF_8).readLine()
        client.close()

        val workersExited = awaitCondition { server.workerCount == 0 }

        assertTrue(workersExited)
    }

    @Test
    fun `answers busy and closes a connection beyond the pending limit`() {
        val server = startServer(ConnectionHandler(dispatcher))
        repeat(WORKER_POOL_SIZE + PENDING_CONNECTION_LIMIT) { connect(server) }
        val extraClient = connect(server)
        extraClient.getOutputStream().write(infoRequestLine())

        val reader = extraClient.getInputStream().bufferedReader(StandardCharsets.UTF_8)
        val answer = reader.readLine()

        val busy = Response(UNKNOWN_REQUEST_ID, Outcome.Failure(AgentError.Busy))
        assertEquals(DecodeResult.Decoded(busy), ResponseCodec.decode(answer.orEmpty()))
        assertEquals(END_OF_STREAM, reader.read())
    }

    @Test
    fun `waits for the request before answering busy`() {
        val server = startServer(ConnectionHandler(dispatcher))
        repeat(WORKER_POOL_SIZE + PENDING_CONNECTION_LIMIT) { connect(server) }
        val extraClient = connect(server).apply { soTimeout = SHORT_CLIENT_READ_TIMEOUT_MS }

        val earlyRead = runCatching { extraClient.getInputStream().read() }

        assertTrue(earlyRead.exceptionOrNull() is SocketTimeoutException, "Read before the request: $earlyRead")
    }

    @Test
    fun `answers nothing and prints nothing when the client left during the request`() {
        val stderr = ByteArrayOutputStream()
        val server = startServer(ConnectionHandler(RequestDispatcher(TOKEN, mapOf(COMMAND_INFO to untilDisconnected))))
        val client = connect(server)
        val firstRead =
            capturingStderr(stderr) {
                client.getOutputStream().write(infoRequestLine())
                client.shutdownOutput()
                client.getInputStream().read()
            }

        assertEquals(END_OF_STREAM, firstRead)
        assertEquals("", stderr.toString(StandardCharsets.UTF_8))
    }

    private val untilDisconnected =
        CommandHandler { _, client ->
            awaitCondition(client::hasDisconnected)
            Outcome.Success(CommandResult.InfoResult(agentVersion = "test", windowCount = 0))
        }

    private fun infoRequestLine(): ByteArray =
        (RequestCodec.encode(Request(1, TOKEN, ProtocolVersion.CURRENT, Command.Info)) + "\n")
            .toByteArray(StandardCharsets.UTF_8)

    private fun <T> capturingStderr(
        stderr: ByteArrayOutputStream,
        action: () -> T,
    ): T {
        val original = System.err
        System.setErr(PrintStream(stderr, true, StandardCharsets.UTF_8))
        try {
            return action()
        } finally {
            System.setErr(original)
        }
    }

    private fun startServer(
        connectionHandler: ConnectionHandler,
        workerIdleTimeoutMs: Long = WORKER_IDLE_TIMEOUT_MS,
    ): AgentServer {
        val server = AgentServer.bind(connectionHandler, workerIdleTimeoutMs).also(openResources::add)
        server.startAccepting()
        return server
    }

    private fun connect(server: AgentServer): Socket =
        Socket(InetAddress.getLoopbackAddress(), server.port)
            .apply { soTimeout = CLIENT_READ_TIMEOUT_MS }
            .also(openResources::add)
}
