package dev.cdb.protocol.response

import dev.cdb.protocol.DecodeResult
import dev.cdb.protocol.tree.BARE_NODE_JSON
import dev.cdb.protocol.tree.bareWireNode
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

class AgentErrorWireTest {
    private fun encodedFailure(error: AgentError): String =
        ResponseCodec.encode(Response(id = 3L, outcome = Response.Outcome.Failure(error)))

    @Test
    fun `writes unauthorized with its code and message`() {
        val expected = """{"id":3,"error":{"code":"unauthorized","message":"The token is missing or wrong"}}"""

        assertEquals(expected, encodedFailure(AgentError.Unauthorized))
    }

    @Test
    fun `writes unsupported version with the supported version`() {
        val expected =
            """{"id":3,"error":{"code":"unsupported_version",""" +
                """"message":"Protocol version not supported; the agent speaks version 1","supported":1}}"""

        assertEquals(expected, encodedFailure(AgentError.UnsupportedVersion(supported = 1)))
    }

    @Test
    fun `writes bad request with its message`() {
        val expected = """{"id":3,"error":{"code":"bad_request","message":"field \"id\" is missing"}}"""

        assertEquals(expected, encodedFailure(AgentError.BadRequest("field \"id\" is missing")))
    }

    @Test
    fun `writes an element miss with its closest names and subject`() {
        val expected =
            """{"id":3,"error":{"code":"not_found","message":"No element matches. Closest: \"Settings\"",""" +
                """"closest":["Settings"],"subject":"element"}}"""

        assertEquals(expected, encodedFailure(AgentError.NotFound(listOf("Settings"), MissingSubject.ELEMENT)))
    }

    @Test
    fun `writes a window miss with its closest titles and subject`() {
        val expected =
            """{"id":3,"error":{"code":"not_found","message":"No window matches","closest":[],"subject":"window"}}"""

        assertEquals(expected, encodedFailure(AgentError.NotFound(emptyList(), MissingSubject.WINDOW)))
    }

    @Test
    fun `writes ambiguous with its matches`() {
        val expected =
            """{"id":3,"error":{"code":"ambiguous",""" +
                """"message":"2 elements match; narrow the selector or pass an index",""" +
                """"matches":[$BARE_NODE_JSON,$BARE_NODE_JSON]}}"""

        assertEquals(expected, encodedFailure(AgentError.Ambiguous(listOf(bareWireNode, bareWireNode))))
    }

    @Test
    fun `writes timeout with its message`() {
        assertEquals(
            """{"id":3,"error":{"code":"timeout","message":"slow"}}""",
            encodedFailure(AgentError.Timeout("slow")),
        )
    }

    @Test
    fun `writes a timeout with closest names and busy reason`() {
        val error = AgentError.Timeout("slow", closest = listOf("Settings"), busy = "app is busy")

        val expected =
            """{"id":3,"error":{"code":"timeout","message":"slow","closest":["Settings"],"busy":"app is busy"}}"""
        assertEquals(expected, encodedFailure(error))
    }

    @Test
    fun `writes an expired wait's timeout with isWaitExpired`() {
        val error = AgentError.Timeout("slow", closest = listOf("Settings"), isWaitExpired = true)

        val expected =
            """{"id":3,"error":{"code":"timeout","message":"slow","closest":["Settings"],"isWaitExpired":true}}"""
        assertEquals(expected, encodedFailure(error))
    }

    @Test
    fun `reads isWaitExpired from a timeout`() {
        val decoded =
            ResponseCodec.decode("""{"id":3,"error":{"code":"timeout","message":"slow","isWaitExpired":true}}""")

        val expected = Response(3L, Response.Outcome.Failure(AgentError.Timeout("slow", isWaitExpired = true)))
        assertEquals(DecodeResult.Decoded(expected), decoded)
    }

    @Test
    fun `reads a timeout without them`() {
        val decoded = ResponseCodec.decode("""{"id":3,"error":{"code":"timeout","message":"slow"}}""")

        val expected = Response(3L, Response.Outcome.Failure(AgentError.Timeout("slow", emptyList(), null)))
        assertEquals(DecodeResult.Decoded(expected), decoded)
    }

    @Test
    fun `writes internal with its message`() {
        assertEquals(
            """{"id":3,"error":{"code":"internal","message":"boom"}}""",
            encodedFailure(AgentError.Internal("boom")),
        )
    }
}
