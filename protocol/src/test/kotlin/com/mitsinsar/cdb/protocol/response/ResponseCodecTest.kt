package com.mitsinsar.cdb.protocol.response

import com.mitsinsar.cdb.protocol.DecodeResult
import com.mitsinsar.cdb.protocol.json.JsonObject
import com.mitsinsar.cdb.protocol.json.JsonString
import com.mitsinsar.cdb.protocol.tree.NodeState
import com.mitsinsar.cdb.protocol.tree.WindowTree
import com.mitsinsar.cdb.protocol.tree.parseObject
import com.mitsinsar.cdb.protocol.tree.sampleNode
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

private const val DEEP_TREE_LEVELS = 200
private const val BOUNDS = """{"x":0,"y":0,"width":1,"height":1}"""

class ResponseCodecTest {
    private fun success(result: CommandResult) = Response(id = 3L, outcome = Response.Outcome.Success(result))

    private fun failure(error: AgentError) = Response(id = 3L, outcome = Response.Outcome.Failure(error))

    private fun roundTrip(response: Response): DecodeResult<Response> =
        ResponseCodec.decode(ResponseCodec.encode(response))

    private fun rejectionOf(line: String): String = (ResponseCodec.decode(line) as DecodeResult.Rejected).reason

    private fun decodedResultOf(line: String): CommandResult {
        val response = (ResponseCodec.decode(line) as DecodeResult.Decoded).value
        return (response.outcome as Response.Outcome.Success).result
    }

    @Test
    fun `round-trips every command result`() {
        val window = WindowTree(index = 0, title = "Main", root = sampleNode())
        val results =
            listOf(
                CommandResult.InfoResult(agentVersion = "0.1.0", windowCount = 2),
                CommandResult.TreeResult(windows = listOf(window), hasTestTags = true),
                CommandResult.Tapped(node = sampleNode()),
                CommandResult.Tapped(node = null),
                CommandResult.ScreenshotResult(
                    pngBase64 = "aGVsbG8=",
                    width = 800,
                    height = 600,
                    scale = 2.0,
                    method = CaptureMethod.SKIKO_SNAPSHOT,
                ),
            )

        results.forEach { result -> assertEquals(DecodeResult.Decoded(success(result)), roundTrip(success(result))) }
    }

    @Test
    fun `round-trips every error with its details`() {
        val errors =
            listOf(
                AgentError.Unauthorized,
                AgentError.UnsupportedVersion(supported = 1),
                AgentError.BadRequest("bad"),
                AgentError.NotFound(listOf("Settings", "Set up")),
                AgentError.NotFound(listOf("Main"), MissingSubject.WINDOW),
                AgentError.Ambiguous(listOf(sampleNode(), sampleNode(name = "Other"))),
                AgentError.Timeout("slow"),
                AgentError.Internal("boom"),
            )

        errors.forEach { error -> assertEquals(DecodeResult.Decoded(failure(error)), roundTrip(failure(error))) }
    }

    @Test
    fun `writes the error code for not found`() {
        val response = failure(AgentError.NotFound(listOf("Settings")))

        val error = parseObject(ResponseCodec.encode(response)).fields.getValue("error") as JsonObject

        assertEquals(JsonString("not_found"), error.fields["code"])
    }

    @Test
    fun `writes the subject of a window miss`() {
        val response = failure(AgentError.NotFound(listOf("Main"), MissingSubject.WINDOW))

        val error = parseObject(ResponseCodec.encode(response)).fields.getValue("error") as JsonObject

        assertEquals(JsonString("window"), error.fields["subject"])
    }

    @Test
    fun `decodes a not found without a subject as an element miss`() {
        val line = """{"id":3,"error":{"code":"not_found","message":"x","closest":["Save"]}}"""

        val decoded = ResponseCodec.decode(line)

        val expected = failure(AgentError.NotFound(listOf("Save"), MissingSubject.ELEMENT))
        assertEquals(DecodeResult.Decoded(expected), decoded)
    }

    @Test
    fun `decodes an unknown subject as an element miss`() {
        val error = """{"code":"not_found","message":"x","closest":[],"subject":"door"}"""

        val decoded = ResponseCodec.decode("""{"id":3,"error":$error}""")

        val expected = failure(AgentError.NotFound(emptyList(), MissingSubject.ELEMENT))
        assertEquals(DecodeResult.Decoded(expected), decoded)
    }

    @Test
    fun `drops a node state it does not know`() {
        val node = """{"role":"B","states":["enabled","hovered"],"bounds":$BOUNDS,"windowIndex":0,"children":[]}"""

        val result = decodedResultOf("""{"id":3,"result":{"kind":"tapped","node":$node}}""")

        assertEquals(setOf(NodeState.ENABLED), (result as CommandResult.Tapped).node?.states)
    }

    @Test
    fun `decodes a capture method it does not know as unknown`() {
        val screenshot = """{"kind":"screenshot","pngBase64":"","width":1,"height":1,"scale":1,"method":"x_ray"}"""

        val result = decodedResultOf("""{"id":3,"result":$screenshot}""")

        assertEquals(CaptureMethod.UNKNOWN, (result as CommandResult.ScreenshotResult).method)
    }

    @Test
    fun `round-trips a nested ui node`() {
        val deepest = sampleNode(name = "Deep")
        val tree = sampleNode(role = "Window", children = listOf(sampleNode(children = listOf(deepest))))
        val response = success(CommandResult.Tapped(node = tree))

        assertEquals(DecodeResult.Decoded(response), roundTrip(response))
    }

    @Test
    fun `round-trips a tree two hundred levels deep`() {
        val leaf = sampleNode(name = "Leaf")
        val chain = (1..DEEP_TREE_LEVELS).fold(leaf) { child, _ -> sampleNode(children = listOf(child)) }
        val window = WindowTree(index = 0, title = "Main", root = chain)
        val response = success(CommandResult.TreeResult(windows = listOf(window), hasTestTags = false))

        assertEquals(DecodeResult.Decoded(response), roundTrip(response))
    }

    @Test
    fun `omits ui node fields that are absent`() {
        val response = success(CommandResult.Tapped(node = sampleNode(name = null)))

        val result = parseObject(ResponseCodec.encode(response)).fields.getValue("result") as JsonObject
        val node = result.fields.getValue("node") as JsonObject

        assertFalse("name" in node.fields)
    }

    @Test
    fun `rejects a response with neither result nor error`() {
        val reason = rejectionOf("""{"id":1}""")

        assertTrue("result" in reason, reason)
    }

    @Test
    fun `rejects an error with an unknown code`() {
        val reason = rejectionOf("""{"id":1,"error":{"code":"melted","message":"x"}}""")

        assertTrue("melted" in reason, reason)
    }

    @Test
    fun `rejects a result of an unknown kind`() {
        val reason = rejectionOf("""{"id":1,"result":{"kind":"teleport"}}""")

        assertTrue("teleport" in reason, reason)
    }

    @Test
    fun `names the nested field that is invalid`() {
        val node = """{"role":"B","states":[],"bounds":{"x":1},"windowIndex":0,"children":[]}"""
        val line = """{"id":1,"result":{"kind":"tapped","node":$node}}"""

        val reason = rejectionOf(line)

        assertTrue("node.bounds.y" in reason, reason)
    }
}
