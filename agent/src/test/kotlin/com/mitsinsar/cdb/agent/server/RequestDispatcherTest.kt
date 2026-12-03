package com.mitsinsar.cdb.agent.server

import com.mitsinsar.cdb.agent.tree.patternTooExpensiveMessage
import com.mitsinsar.cdb.protocol.ProtocolVersion
import com.mitsinsar.cdb.protocol.request.COMMAND_INFO
import com.mitsinsar.cdb.protocol.request.Command
import com.mitsinsar.cdb.protocol.request.PatternTooExpensiveException
import com.mitsinsar.cdb.protocol.request.Request
import com.mitsinsar.cdb.protocol.request.RequestCodec
import com.mitsinsar.cdb.protocol.response.AgentError
import com.mitsinsar.cdb.protocol.response.CommandResult
import com.mitsinsar.cdb.protocol.response.Response
import com.mitsinsar.cdb.protocol.response.Response.Outcome
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertInstanceOf
import org.junit.jupiter.api.Test

class RequestDispatcherTest {
    private val token = "right-token"
    private val connectedClient = ClientLink { false }
    private val infoResult = Outcome.Success(CommandResult.InfoResult(agentVersion = "test", windowCount = 0))
    private val dispatcher = RequestDispatcher(token, mapOf(COMMAND_INFO to CommandHandler { _, _ -> infoResult }))

    @Test
    fun `answers with the handler outcome when the request is valid`() {
        val response = dispatcher.dispatch(infoLine(id = 7), connectedClient)

        assertEquals(Response(7, infoResult), response)
    }

    @Test
    fun `refuses a request with the wrong token`() {
        val response = dispatcher.dispatch(infoLine(id = 1, requestToken = "wrong-token"), connectedClient)

        assertEquals(Response(1, Outcome.Failure(AgentError.Unauthorized)), response)
    }

    @Test
    fun `refuses an unsupported protocol version`() {
        val response =
            dispatcher.dispatch(
                infoLine(id = 2, protocolVersion = ProtocolVersion.CURRENT + 1),
                connectedClient,
            )

        assertEquals(Response(2, Outcome.Failure(AgentError.UnsupportedVersion(1))), response)
    }

    @Test
    fun `refuses a request with the wrong token when the command is unknown`() {
        val response =
            dispatcher.dispatch(
                """{"id":8,"token":"wrong-token","protocolVersion":1,"command":"fly"}""",
                connectedClient,
            )

        assertEquals(Response(8, Outcome.Failure(AgentError.Unauthorized)), response)
    }

    @Test
    fun `reports unsupported version before decoding the command`() {
        val response =
            dispatcher.dispatch(
                """{"id":9,"token":"$token","protocolVersion":2,"command":"fly"}""",
                connectedClient,
            )

        assertEquals(Response(9, Outcome.Failure(AgentError.UnsupportedVersion(1))), response)
    }

    @Test
    fun `answers bad_request for malformed json`() {
        val response = dispatcher.dispatch("{not json", connectedClient)

        assertInstanceOf(AgentError.BadRequest::class.java, (response.outcome as Outcome.Failure).error)
    }

    @Test
    fun `answers bad_request when no handler serves the command`() {
        val line = RequestCodec.encode(Request(3, token, ProtocolVersion.CURRENT, Command.Dump(window = null)))

        val response = dispatcher.dispatch(line, connectedClient)

        assertInstanceOf(AgentError.BadRequest::class.java, (response.outcome as Outcome.Failure).error)
    }

    @Test
    fun `returns internal error when a handler throws`() {
        val failingDispatcher = RequestDispatcher(token, mapOf(COMMAND_INFO to throwingThenAnswering()))

        val failed = failingDispatcher.dispatch(infoLine(id = 4), connectedClient)
        val next = failingDispatcher.dispatch(infoLine(id = 5), connectedClient)

        assertEquals(Response(4, Outcome.Failure(AgentError.Internal("java.lang.IllegalStateException: boom"))), failed)
        assertEquals(Response(5, infoResult), next)
    }

    @Test
    fun `answers bad_request when a handler's regex is too expensive`() {
        val costly = CommandHandler { _, _ -> throw PatternTooExpensiveException("(.*a){8}b") }
        val costlyDispatcher = RequestDispatcher(token, mapOf(COMMAND_INFO to costly))

        val response = costlyDispatcher.dispatch(infoLine(id = 6), connectedClient)

        val refusal = AgentError.BadRequest(patternTooExpensiveMessage("(.*a){8}b"))
        assertEquals(Response(6, Outcome.Failure(refusal)), response)
    }

    private fun throwingThenAnswering(): CommandHandler {
        var hasThrown = false
        return CommandHandler { _, _ ->
            if (hasThrown) return@CommandHandler infoResult
            hasThrown = true
            error("boom")
        }
    }

    private fun infoLine(
        id: Long,
        requestToken: String = token,
        protocolVersion: Int = ProtocolVersion.CURRENT,
    ): String = RequestCodec.encode(Request(id, requestToken, protocolVersion, Command.Info))
}
