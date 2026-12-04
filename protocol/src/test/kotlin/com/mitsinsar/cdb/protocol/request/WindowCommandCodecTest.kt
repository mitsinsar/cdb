package com.mitsinsar.cdb.protocol.request

import com.mitsinsar.cdb.protocol.DecodeResult
import com.mitsinsar.cdb.protocol.ProtocolVersion
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

private const val ENVELOPE = """{"id":7,"token":"secret","protocolVersion":1,"""

class WindowCommandCodecTest {
    private fun request(command: Command) =
        Request(id = 7L, token = "secret", protocolVersion = ProtocolVersion.CURRENT, command = command)

    private fun assertRoundTrips(command: Command) {
        assertEquals(DecodeResult.Decoded(request(command)), RequestCodec.decode(RequestCodec.encode(request(command))))
    }

    private fun rejectionOf(change: String): String =
        (RequestCodec.decode("""$ENVELOPE"command":"window","change":$change}""") as DecodeResult.Rejected).reason

    @Test
    fun `round trips a windows request`() {
        assertRoundTrips(Command.ListWindows)
        assertEquals("""$ENVELOPE"command":"windows"}""", RequestCodec.encode(request(Command.ListWindows)))
    }

    @Test
    fun `round trips each window change`() {
        val window = WindowSelector.ByTitle("Main")
        val changes =
            listOf(
                WindowChange.Focus,
                WindowChange.Move(-19_000, -19_500),
                WindowChange.Resize(800, 600),
                WindowChange.Minimise,
                WindowChange.Restore,
                WindowChange.Close(timeoutMs = 5_000L),
            )

        changes.forEach { change -> assertRoundTrips(Command.ChangeWindow(window, change)) }
    }

    @Test
    fun `round trips a change without a window`() {
        val command = Command.ChangeWindow(window = null, change = WindowChange.Move(-19_000, -19_500))

        val expected = """$ENVELOPE"command":"window","change":{"kind":"move","x":-19000,"y":-19500}}"""
        assertEquals(expected, RequestCodec.encode(request(command)))
        assertRoundTrips(command)
    }

    @Test
    fun `rejects a size of zero`() {
        val reason = rejectionOf("""{"kind":"resize","width":0,"height":600}""")

        assertTrue("change.width" in reason, reason)
    }

    @Test
    fun `rejects a size over the maximum`() {
        val reason = rejectionOf("""{"kind":"resize","width":800,"height":${WINDOW_MAX_SIZE + 1}}""")

        assertTrue("change.height" in reason, reason)
    }

    @Test
    fun `rejects a position beyond the maximum`() {
        val reason = rejectionOf("""{"kind":"move","x":${WINDOW_MAX_COORDINATE + 1},"y":0}""")

        assertTrue("change.x" in reason, reason)
    }

    @Test
    fun `rejects a close timeout over the maximum`() {
        val reason = rejectionOf("""{"kind":"close","timeoutMs":${WINDOW_CLOSE_MAX_TIMEOUT_MS + 1}}""")

        assertTrue("change.timeoutMs" in reason, reason)
    }

    @Test
    fun `rejects a position below the minimum`() {
        val reason = rejectionOf("""{"kind":"move","x":0,"y":${-WINDOW_MAX_COORDINATE - 1}}""")

        assertTrue("change.y" in reason, reason)
    }

    @Test
    fun `rejects a negative close timeout`() {
        val reason = rejectionOf("""{"kind":"close","timeoutMs":-1}""")

        assertTrue("change.timeoutMs" in reason, reason)
    }

    @Test
    fun `rejects an unknown change kind`() {
        val reason = rejectionOf("""{"kind":"shake"}""")

        assertTrue("change.kind" in reason && "shake" in reason, reason)
    }

    @Test
    fun `round trips a dialog choose and a dialog cancel`() {
        val window = WindowSelector.ByTitle("Open")

        assertRoundTrips(Command.DialogChoose(window, listOf("/tmp/one.txt", "/tmp/two.txt")))
        assertRoundTrips(Command.DialogChoose(window = null, paths = listOf("/tmp/one.txt")))
        assertRoundTrips(Command.DialogCancel(window))
        assertRoundTrips(Command.DialogCancel(window = null))
    }

    @Test
    fun `rejects a dialog choose with no paths`() {
        val result = RequestCodec.decode("""$ENVELOPE"command":"dialogChoose","paths":[]}""")

        val reason = (result as DecodeResult.Rejected).reason
        assertTrue("paths" in reason, reason)
    }

    @Test
    fun `rejects a dialog choose with more than 1000 paths`() {
        val paths = List(DIALOG_MAX_PATHS + 1) { index -> "\"/tmp/$index\"" }.joinToString(",")

        val result = RequestCodec.decode("""$ENVELOPE"command":"dialogChoose","paths":[$paths]}""")

        val reason = (result as DecodeResult.Rejected).reason
        assertTrue("paths" in reason, reason)
    }
}
