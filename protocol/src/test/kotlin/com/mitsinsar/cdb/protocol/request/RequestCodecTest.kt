package com.mitsinsar.cdb.protocol.request

import com.mitsinsar.cdb.protocol.DecodeResult
import com.mitsinsar.cdb.protocol.ProtocolVersion
import com.mitsinsar.cdb.protocol.tree.parseObject
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class RequestCodecTest {
    private fun request(command: Command) =
        Request(id = 7L, token = "secret", protocolVersion = ProtocolVersion.CURRENT, command = command)

    private fun roundTrip(command: Command): DecodeResult<Request> =
        RequestCodec.decode(RequestCodec.encode(request(command)))

    private fun rejectionOf(line: String): String = (RequestCodec.decode(line) as DecodeResult.Rejected).reason

    @Test
    fun `round-trips every command`() {
        val commands =
            listOf(
                Command.Info,
                Command.Dump(window = null),
                Command.Dump(window = WindowSelector.ByTitle("Main")),
                Command.Tap(TapTarget.ByText("Save", TextMatch.CONTAINS, index = 2), WindowSelector.ByIndex(1)),
                Command.Tap(TapTarget.ByText("Save", TextMatch.EXACT, index = null), window = null),
                Command.Tap(TapTarget.ByTag("save_button", index = null), window = null),
                Command.Tap(TapTarget.At(x = 12.5, y = 30.0), window = null),
                Command.Screenshot(window = WindowSelector.ByTitle("Main")),
            )

        commands.forEach { command -> assertEquals(DecodeResult.Decoded(request(command)), roundTrip(command)) }
    }

    @Test
    fun `encodes a plain screenshot request as before`() {
        val line = RequestCodec.encode(request(Command.Screenshot(window = null)))

        assertEquals("""{"id":7,"token":"secret","protocolVersion":1,"command":"screenshot"}""", line)
    }

    @Test
    fun `round trips a screenshot request with its tree`() {
        val command = Command.Screenshot(WindowSelector.ByIndex(0), withTree = true)

        val line = RequestCodec.encode(request(command))

        assertTrue(""""withTree":true""" in line)
        assertEquals(DecodeResult.Decoded(request(command)), roundTrip(command))
    }

    @Test
    fun `writes command arguments beside the command`() {
        val command = Command.Dump(WindowSelector.ByTitle("Main"))

        val fields = parseObject(RequestCodec.encode(request(command))).fields.keys

        assertEquals(setOf("id", "token", "protocolVersion", "command", "window"), fields)
    }

    @Test
    fun `omits the window when none is selected`() {
        val fields = parseObject(RequestCodec.encode(request(Command.Dump(window = null)))).fields

        assertFalse("window" in fields)
    }

    @Test
    fun `rejects a request without a token`() {
        val reason = rejectionOf("""{"id":1,"protocolVersion":1,"command":"info"}""")

        assertTrue("token" in reason, reason)
    }

    @Test
    fun `rejects an unknown command`() {
        val reason = rejectionOf("""{"id":1,"token":"t","protocolVersion":1,"command":"fly"}""")

        assertTrue("fly" in reason, reason)
    }

    @Test
    fun `rejects an id that is not an integer`() {
        val reason = rejectionOf("""{"id":1.5,"token":"t","protocolVersion":1,"command":"info"}""")

        assertTrue("id" in reason, reason)
    }

    @Test
    fun `rejects a window with neither title nor index`() {
        val reason = rejectionOf("""{"id":1,"token":"t","protocolVersion":1,"command":"dump","window":{}}""")

        assertTrue("window" in reason, reason)
    }

    @Test
    fun `rejects a tap target of an unknown kind`() {
        val line = """{"id":1,"token":"t","protocolVersion":1,"command":"tap","target":{"kind":"drag"}}"""

        val reason = rejectionOf(line)

        assertTrue("drag" in reason, reason)
    }

    @Test
    fun `rejects a text match it does not know`() {
        val target = """{"kind":"text","text":"Save","match":"fuzzy"}"""

        val reason = rejectionOf("""{"id":1,"token":"t","protocolVersion":1,"command":"tap","target":$target}""")

        assertTrue("fuzzy" in reason, reason)
    }

    @Test
    fun `rejects a line that is not json`() {
        val reason = rejectionOf("not json")

        assertTrue("JSON" in reason, reason)
    }

    @Test
    fun `decodes the envelope when the command is unknown`() {
        val envelope = RequestCodec.decodeEnvelope("""{"id":3,"token":"t","protocolVersion":2,"command":"fly"}""")

        assertEquals(DecodeResult.Decoded(RequestEnvelope(id = 3, token = "t", protocolVersion = 2)), envelope)
    }

    @Test
    fun `decodes the command apart from the envelope`() {
        val command = RequestCodec.decodeCommand(RequestCodec.encode(request(Command.Dump(WindowSelector.ByIndex(0)))))

        assertEquals(DecodeResult.Decoded(Command.Dump(WindowSelector.ByIndex(0))), command)
    }

    @Test
    fun `rejects an envelope without a protocol version`() {
        val envelope = RequestCodec.decodeEnvelope("""{"id":3,"token":"t","command":"info"}""")

        assertTrue(envelope is DecodeResult.Rejected)
    }
}
