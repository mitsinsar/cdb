package com.mitsinsar.cdb.protocol.response

import com.mitsinsar.cdb.protocol.DecodeResult
import com.mitsinsar.cdb.protocol.request.ElementCheck
import com.mitsinsar.cdb.protocol.request.TextMatch
import com.mitsinsar.cdb.protocol.tree.NodeState
import com.mitsinsar.cdb.protocol.tree.sampleNode
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Test

class CheckResultCodecTest {
    private fun success(result: CommandResult) = Response(id = 3L, outcome = Response.Outcome.Success(result))

    private fun failure(error: AgentError) = Response(id = 3L, outcome = Response.Outcome.Failure(error))

    private fun assertRoundTrips(response: Response) {
        assertEquals(DecodeResult.Decoded(response), ResponseCodec.decode(ResponseCodec.encode(response)))
    }

    @Test
    fun `round-trips a matches result`() {
        assertRoundTrips(success(CommandResult.Matches(listOf(sampleNode(), sampleNode(name = "Other")))))
        assertRoundTrips(success(CommandResult.Matches(emptyList())))
    }

    @Test
    fun `encodes matches nodes without their children`() {
        val parent = sampleNode(children = listOf(sampleNode(name = "Inner")))

        val encoded = ResponseCodec.encode(success(CommandResult.Matches(listOf(parent))))

        assertFalse(encoded.contains("Inner"))
        val decoded = ResponseCodec.decode(encoded) as DecodeResult.Decoded
        assertEquals(success(CommandResult.Matches(listOf(sampleNode()))), decoded.value)
    }

    @Test
    fun `round-trips an asserted result`() {
        assertRoundTrips(success(CommandResult.Asserted(sampleNode())))
        assertRoundTrips(success(CommandResult.Asserted(null)))
    }

    @Test
    fun `round-trips a check failed error for every check`() {
        val checks =
            listOf(
                ElementCheck.Exists,
                ElementCheck.Gone,
                ElementCheck.HasValue("Ada", TextMatch.REGEX),
                ElementCheck.HasState(NodeState.SELECTED, isExpected = true),
            )

        checks.forEach { check -> assertRoundTrips(failure(AgentError.CheckFailed(check, sampleNode()))) }
    }

    @Test
    fun `names the check_failed code on the wire`() {
        val encoded = ResponseCodec.encode(failure(AgentError.CheckFailed(ElementCheck.Gone, sampleNode())))

        assertEquals(true, encoded.contains("\"code\":\"check_failed\""))
    }
}
