package com.mitsinsar.cdb.client.connection

import com.mitsinsar.cdb.client.samplePortFile
import com.mitsinsar.cdb.protocol.DecodeResult
import com.mitsinsar.cdb.protocol.request.Command
import com.mitsinsar.cdb.protocol.request.RequestCodec
import com.mitsinsar.cdb.protocol.response.AgentError
import com.mitsinsar.cdb.protocol.response.CommandResult
import com.mitsinsar.cdb.protocol.response.Response
import com.mitsinsar.cdb.protocol.response.ResponseCodec
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import java.io.IOException
import java.net.ConnectException

class AgentClientTest {
    private val portFile = samplePortFile(pid = 101, name = "Notes")
    private val info = CommandResult.InfoResult("0.1.0", 2)

    @Test
    fun `answers with the outcome when the response id matches`() {
        val client = clientReplying { id -> answerLine(id) }

        val result = client.send(Command.Info)

        assertEquals(ClientResult.Answered(Response.Outcome.Success(info)), result)
    }

    @Test
    fun `numbers requests from 1`() {
        val sent = mutableListOf<Long>()
        val client = clientReplying { id -> answerLine(id).also { sent.add(id) } }

        client.send(Command.Info)
        client.send(Command.Info)

        assertEquals(listOf(1L, 2L), sent)
    }

    @Test
    fun `is unreachable when the response id does not match`() {
        val client = clientReplying { id -> answerLine(id + 1) }

        val result = client.send(Command.Info)

        assertTrue(result is ClientResult.Unreachable)
    }

    @Test
    fun `answers busy whatever the response id`() {
        val busy = Response.Outcome.Failure(AgentError.Busy)
        val client = clientReplying { ResponseCodec.encode(Response(0L, busy)) }

        val result = client.send(Command.Info)

        assertEquals(ClientResult.Answered(busy), result)
    }

    @Test
    fun `is unreachable when the response cannot be decoded`() {
        val client = clientReplying { "not json" }

        val result = client.send(Command.Info)

        assertTrue(result is ClientResult.Unreachable)
    }

    @Test
    fun `is unreachable when the agent closes the connection`() {
        val client = AgentClient(portFile) { fakeExchange { null } }

        val result = client.send(Command.Info)

        assertTrue(result is ClientResult.Unreachable)
    }

    @Test
    fun `is unreachable when reading fails`() {
        val client = AgentClient(portFile) { fakeExchange { throw IOException("Read timed out") } }

        val result = client.send(Command.Info)

        assertEquals(ClientResult.Unreachable("could not talk to the agent: Read timed out"), result)
    }

    @Test
    fun `is refused when nothing listens on the port`() {
        val client = AgentClient(portFile) { throw ConnectException("Connection refused") }

        val result = client.send(Command.Info)

        assertEquals(ClientResult.Refused("could not talk to the agent: Connection refused"), result)
    }

    @Test
    fun `reads the answer with the timeout given for the request`() {
        val readTimeouts = mutableListOf<Long>()
        val client =
            AgentClient(portFile) {
                timedFakeExchange { line, readTimeoutMs ->
                    readTimeouts.add(readTimeoutMs)
                    answerLine(requestIdOf(line))
                }
            }

        client.send(Command.Info, readTimeoutMs = 42_000)
        client.send(Command.Info)

        assertEquals(listOf(42_000L, REQUEST_TIMEOUT_MS), readTimeouts)
    }

    private fun clientReplying(reply: (Long) -> String): AgentClient =
        AgentClient(portFile) { fakeExchange { line -> reply(requestIdOf(line)) } }

    private fun requestIdOf(line: String): Long = (RequestCodec.decode(line) as DecodeResult.Decoded).value.id

    private fun answerLine(id: Long): String = ResponseCodec.encode(Response(id, Response.Outcome.Success(info)))
}
