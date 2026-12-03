package com.mitsinsar.cdb.protocol.request

import com.mitsinsar.cdb.protocol.DecodeResult
import com.mitsinsar.cdb.protocol.ProtocolVersion
import com.mitsinsar.cdb.protocol.tree.Point
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

private const val ENVELOPE = """{"id":7,"token":"secret","protocolVersion":1,"""
private const val SAVE_TARGET = """{"kind":"text","text":"Save","match":"exact"}"""
private const val LIST_TARGET = """{"kind":"tag","tag":"list"}"""
private const val POINT_TARGET = """{"kind":"at","x":1,"y":2}"""

class GestureCodecTest {
    private val save = TapTarget.ByText("Save", TextMatch.EXACT, index = null)
    private val list = TapTarget.ByTag("list", index = null)
    private val window = WindowSelector.ByTitle("Main")

    private fun request(command: Command) =
        Request(id = 7L, token = "secret", protocolVersion = ProtocolVersion.CURRENT, command = command)

    private fun assertRoundTrips(command: Command) {
        val decoded = RequestCodec.decode(RequestCodec.encode(request(command)))

        assertEquals(DecodeResult.Decoded(request(command)), decoded)
    }

    private fun rejectionOf(line: String): String = (RequestCodec.decode(line) as DecodeResult.Rejected).reason

    @Test
    fun `round-trips doubleTap`() {
        assertRoundTrips(Command.DoubleTap(save, window))
        assertRoundTrips(Command.DoubleTap(TapTarget.At(1.0, 2.0), window = null))
    }

    @Test
    fun `round-trips rightClick`() {
        assertRoundTrips(Command.RightClick(save, window))
        assertRoundTrips(Command.RightClick(TapTarget.At(1.0, 2.0), window = null))
    }

    @Test
    fun `round-trips hover`() {
        assertRoundTrips(Command.Hover(save, window))
        assertRoundTrips(Command.Hover(TapTarget.At(1.0, 2.0), window = null))
    }

    @Test
    fun `round-trips longPress`() {
        assertRoundTrips(Command.LongPress(save, window, holdMs = 1_000L))
        assertRoundTrips(Command.LongPress(TapTarget.At(1.0, 2.0), window = null, holdMs = 600L))
    }

    @Test
    fun `round-trips scroll`() {
        assertRoundTrips(Command.Scroll(list, window, ScrollDirection.LEFT, steps = 3))
        assertRoundTrips(Command.Scroll(container = null, window = null, direction = ScrollDirection.UP, steps = 1))
    }

    @Test
    fun `round-trips scrollUntil`() {
        assertRoundTrips(Command.ScrollUntil(save, list, window, ScrollDirection.RIGHT, maxSteps = 50, timeoutMs = 9L))
        assertRoundTrips(Command.ScrollUntil(save, null, null, ScrollDirection.DOWN, maxSteps = 1, timeoutMs = 1L))
    }

    @Test
    fun `round-trips drag`() {
        assertRoundTrips(Command.Drag(save, list, window, steps = 10, durationMs = 300L))
        assertRoundTrips(Command.Drag(TapTarget.At(1.0, 2.0), TapTarget.At(3.0, 4.0), null, 2, 50L))
    }

    @Test
    fun `writes a scroll with a lower case direction and no container`() {
        val scroll = Command.Scroll(container = null, window = null, direction = ScrollDirection.DOWN, steps = 3)

        val expected = """$ENVELOPE"command":"scroll","direction":"down","steps":3}"""
        assertEquals(expected, RequestCodec.encode(request(scroll)))
    }

    @Test
    fun `writes a drag between two points`() {
        val drag = Command.Drag(TapTarget.At(1.0, 2.0), save, window = null, steps = 10, durationMs = 300L)

        val expected =
            """$ENVELOPE"command":"drag","from":$POINT_TARGET,"to":$SAVE_TARGET,"steps":10,"durationMs":300}"""
        assertEquals(expected, RequestCodec.encode(request(drag)))
    }

    @Test
    fun `encodes a drag without via as before`() {
        val drag = Command.Drag(save, list, window = null, steps = 10, durationMs = 300L, via = emptyList())

        val expected =
            """$ENVELOPE"command":"drag","from":$SAVE_TARGET,"to":$LIST_TARGET,"steps":10,"durationMs":300}"""
        assertEquals(expected, RequestCodec.encode(request(drag)))
    }

    @Test
    fun `encodes via points in order`() {
        val via = listOf(Point(5.0, 6.0), Point(7.5, 8.0))
        val drag = Command.Drag(save, list, window = null, steps = 10, durationMs = 300L, via = via)

        val expected =
            """$ENVELOPE"command":"drag","from":$SAVE_TARGET,"to":$LIST_TARGET,"steps":10,"durationMs":300,""" +
                """"via":[{"x":5,"y":6},{"x":7.5,"y":8}]}"""
        assertEquals(expected, RequestCodec.encode(request(drag)))
    }

    @Test
    fun `decodes a drag without via to an empty list`() {
        val line = """$ENVELOPE"command":"drag","from":$SAVE_TARGET,"to":$LIST_TARGET,"steps":10,"durationMs":300}"""

        val decoded = RequestCodec.decode(line)

        assertEquals(DecodeResult.Decoded(request(Command.Drag(save, list, null, 10, 300L))), decoded)
    }

    @Test
    fun `rejects a via point without y`() {
        val line =
            """$ENVELOPE"command":"drag","from":$SAVE_TARGET,"to":$LIST_TARGET,"steps":10,"durationMs":300,""" +
                """"via":[{"x":5}]}"""

        assertTrue(rejectionOf(line).contains("via[0].y"), rejectionOf(line))
    }

    @Test
    fun `rejects scrollUntil whose target is a point`() {
        val line =
            """$ENVELOPE"command":"scrollUntil","target":$POINT_TARGET,"direction":"down","maxSteps":5,"timeoutMs":9}"""

        assertTrue(rejectionOf(line).contains("target"))
    }

    @Test
    fun `rejects a scroll whose container is a point`() {
        val line = """$ENVELOPE"command":"scroll","container":$POINT_TARGET,"direction":"down","steps":3}"""

        assertTrue(rejectionOf(line).contains("container"))
    }

    @Test
    fun `rejects a scroll direction it does not know`() {
        val line = """$ENVELOPE"command":"scroll","container":$LIST_TARGET,"direction":"sideways","steps":3}"""

        assertTrue(rejectionOf(line).contains("direction"))
    }

    @Test
    fun `rejects a scrollUntil whose container is a point`() {
        val line =
            """$ENVELOPE"command":"scrollUntil","target":$SAVE_TARGET,"container":$POINT_TARGET,""" +
                """"direction":"down","maxSteps":5,"timeoutMs":9}"""

        assertTrue(rejectionOf(line).contains("container"))
    }
}
