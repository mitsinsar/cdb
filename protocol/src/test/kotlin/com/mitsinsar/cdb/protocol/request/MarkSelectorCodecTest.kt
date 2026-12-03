package com.mitsinsar.cdb.protocol.request

import com.mitsinsar.cdb.protocol.DecodeResult
import com.mitsinsar.cdb.protocol.ProtocolVersion
import com.mitsinsar.cdb.protocol.tree.Bounds
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

private const val ENVELOPE = """{"id":7,"token":"secret","protocolVersion":1,"""
private const val SAVE_ELEMENT =
    """{"role":"push button","name":"Save","windowIndex":0,"bounds":{"x":0,"y":295,"width":101,"height":36}}"""

class MarkSelectorCodecTest {
    private val saveBounds = Bounds(x = 0.0, y = 295.0, width = 101.0, height = 36.0)
    private val save = MarkedElement("push button", "Save", "save_button", windowIndex = 0, bounds = saveBounds)

    private fun request(command: Command) =
        Request(id = 7L, token = "secret", protocolVersion = ProtocolVersion.CURRENT, command = command)

    private fun assertRoundTrips(command: Command) {
        val decoded = RequestCodec.decode(RequestCodec.encode(request(command)))

        assertEquals(DecodeResult.Decoded(request(command)), decoded)
    }

    private fun rejectionOf(line: String): String = (RequestCodec.decode(line) as DecodeResult.Rejected).reason

    private fun tapLine(target: String) = """$ENVELOPE"command":"tap","target":$target}"""

    @Test
    fun `round trips a mark with every field`() {
        assertRoundTrips(Command.Tap(TapTarget.ByMark(12, save), window = null))
    }

    @Test
    fun `round trips a mark without name and tag`() {
        val unnamed = TapTarget.ByMark(3, save.copy(name = null, testTag = null))

        val line = RequestCodec.encode(request(Command.Tap(unnamed, window = null)))

        assertRoundTrips(Command.Tap(unnamed, window = null))
        assertFalse("name" in line)
        assertFalse("testTag" in line)
    }

    @Test
    fun `rejects a mark number of zero`() {
        val reason = rejectionOf(tapLine("""{"kind":"mark","number":0,"element":$SAVE_ELEMENT}"""))

        assertTrue("target.number" in reason)
    }

    @Test
    fun `rejects a mark with a blank role`() {
        val element = SAVE_ELEMENT.replace("push button", " ")

        val reason = rejectionOf(tapLine("""{"kind":"mark","number":12,"element":$element}"""))

        assertTrue("target.element.role" in reason)
    }

    @Test
    fun `accepts a mark where an element target is required`() {
        val line = """$ENVELOPE"command":"find","target":{"kind":"mark","number":12,"element":$SAVE_ELEMENT}}"""

        val decoded = RequestCodec.decode(line)

        val expected = Command.Find(TapTarget.ByMark(12, save.copy(testTag = null)), window = null)
        assertEquals(DecodeResult.Decoded(request(expected)), decoded)
    }
}
