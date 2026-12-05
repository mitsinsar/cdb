package com.mitsinsar.cdb.protocol.response

import com.mitsinsar.cdb.protocol.DecodeResult
import com.mitsinsar.cdb.protocol.tree.BARE_NODE_JSON
import com.mitsinsar.cdb.protocol.tree.Bounds
import com.mitsinsar.cdb.protocol.tree.bareWireNode
import com.mitsinsar.cdb.protocol.window.WindowInfo
import com.mitsinsar.cdb.protocol.window.WindowKind
import com.mitsinsar.cdb.protocol.window.WindowState
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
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
    fun `round trips an ambiguous window choice`() {
        val windows = listOf(sampleWindow(index = 0, title = "Main"), sampleWindow(index = 1, title = "Main"))
        val error = AgentError.Ambiguous(matches = emptyList(), windows = windows)
        val response = Response(id = 3L, outcome = Response.Outcome.Failure(error))

        assertEquals(DecodeResult.Decoded(response), ResponseCodec.decode(ResponseCodec.encode(response)))
    }

    @Test
    fun `writes an element ambiguity as before`() {
        val encoded = encodedFailure(AgentError.Ambiguous(listOf(bareWireNode)))

        assertFalse("windows" in encoded, encoded)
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

    @Test
    fun `round trips busy`() {
        val busy = Response(3L, Response.Outcome.Failure(AgentError.Busy))

        val decoded = ResponseCodec.decode(ResponseCodec.encode(busy))

        assertEquals(DecodeResult.Decoded(busy), decoded)
    }

    private fun sampleWindow(
        index: Int,
        title: String,
    ) = WindowInfo(
        index = index,
        title = title,
        kind = WindowKind.FRAME,
        bounds = Bounds(-19_000.0, -19_500.0, 800.0, 600.0),
        scale = 1.0,
        states = listOf(WindowState.RESIZABLE),
        ownerIndex = null,
    )

    @Test
    fun `round-trips a hook failure of a route`() {
        val error = AgentError.HookFailed(FailedHook.Route("settings"), "java.lang.IllegalStateException: no")

        assertFailureRoundTrips(error)
    }

    @Test
    fun `round-trips a hook failure of a link`() {
        assertFailureRoundTrips(AgentError.HookFailed(FailedHook.Link("cdbsample://dialog"), "java.lang.Error: no"))
    }

    @Test
    fun `writes the link handler subject as link_handler`() {
        val encoded = encodedFailure(AgentError.NotFound(closest = emptyList(), subject = MissingSubject.LINK_HANDLER))

        assertTrue(encoded.contains(""""subject":"link_handler""""), encoded)
    }

    @Test
    fun `round-trips each new missing subject`() {
        listOf(MissingSubject.STATE, MissingSubject.ROUTE, MissingSubject.LINK_HANDLER).forEach { subject ->
            assertFailureRoundTrips(AgentError.NotFound(closest = listOf("counter"), subject = subject))
        }
    }

    @Test
    fun `round-trips the file dialog subject and reason`() {
        assertFailureRoundTrips(AgentError.NotFound(closest = emptyList(), subject = MissingSubject.FILE_DIALOG))
        assertFailureRoundTrips(AgentError.NotFound(closest = emptyList(), reason = NotFoundReason.IN_FILE_DIALOG))
    }

    @Test
    fun `round-trips the still scrolled out reason`() {
        assertFailureRoundTrips(
            AgentError.NotFound(closest = emptyList(), reason = NotFoundReason.STILL_SCROLLED_OUT, steps = 50),
        )
    }

    @Test
    fun `round-trips the only scrolled out reason with its count`() {
        assertFailureRoundTrips(
            AgentError.NotFound(closest = emptyList(), reason = NotFoundReason.ONLY_SCROLLED_OUT, count = 3),
        )
    }

    @Test
    fun `writes no count when a miss has none`() {
        val encoded = encodedFailure(AgentError.NotFound(closest = emptyList()))

        assertFalse(encoded.contains("\"count\""), encoded)
    }

    @Test
    fun `reads an unknown not found reason as no reason`() {
        val encoded =
            """{"id":3,"error":{"code":"not_found","message":"No element matches","closest":[],""" +
                """"reason":"some_future_reason","count":2}}"""

        val decoded = ResponseCodec.decode(encoded)

        val expected = Response(3L, Response.Outcome.Failure(AgentError.NotFound(closest = emptyList(), count = 2)))
        assertEquals(DecodeResult.Decoded(expected), decoded)
    }

    @Test
    fun `describes a missing file dialog as no file dialog open`() {
        val error = AgentError.NotFound(closest = emptyList(), subject = MissingSubject.FILE_DIALOG)

        assertEquals("No file dialog open", error.describe())
    }

    private fun assertFailureRoundTrips(error: AgentError) {
        val response = Response(id = 3L, outcome = Response.Outcome.Failure(error))

        assertEquals(DecodeResult.Decoded(response), ResponseCodec.decode(ResponseCodec.encode(response)))
    }
}
