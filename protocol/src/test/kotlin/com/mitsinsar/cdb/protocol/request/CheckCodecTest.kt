package com.mitsinsar.cdb.protocol.request

import com.mitsinsar.cdb.protocol.DecodeResult
import com.mitsinsar.cdb.protocol.ProtocolVersion
import com.mitsinsar.cdb.protocol.tree.NodeState
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

private const val ENVELOPE = """{"id":7,"token":"secret","protocolVersion":1,"""
private const val SAVE_TARGET = """{"kind":"text","text":"Save","match":"exact"}"""
private const val POINT_TARGET = """{"kind":"at","x":1,"y":2}"""

class CheckCodecTest {
    private val save = TapTarget.ByText("Save", TextMatch.EXACT, index = null)
    private val window = WindowSelector.ByTitle("Main")

    private fun request(command: Command) =
        Request(id = 7L, token = "secret", protocolVersion = ProtocolVersion.CURRENT, command = command)

    private fun assertRoundTrips(command: Command) {
        val decoded = RequestCodec.decode(RequestCodec.encode(request(command)))

        assertEquals(DecodeResult.Decoded(request(command)), decoded)
    }

    private fun rejectionOf(line: String): String = (RequestCodec.decode(line) as DecodeResult.Rejected).reason

    private fun waitLine(condition: String): String =
        """$ENVELOPE"command":"wait","condition":$condition,"timeoutMs":1,"pollMs":1,"quietForMs":0}"""

    @Test
    fun `round-trips find`() {
        assertRoundTrips(Command.Find(save, window))
        assertRoundTrips(Command.Find(TapTarget.ByRole("Button", index = 2), window = null))
    }

    @Test
    fun `round-trips assert with every check`() {
        val checks =
            listOf(
                ElementCheck.Exists,
                ElementCheck.Gone,
                ElementCheck.HasValue("Ada", TextMatch.CONTAINS),
                ElementCheck.HasState(NodeState.CHECKED, isExpected = false),
            )

        checks.forEach { check -> assertRoundTrips(Command.Assert(save, check, window)) }
    }

    @Test
    fun `round-trips a holds wait condition`() {
        val holds = WaitCondition.Holds(save, ElementCheck.HasState(NodeState.ENABLED, isExpected = true))
        val wait = Command.Wait(holds, window = null, timeoutMs = 5_000L, pollMs = 100L, quietForMs = 0L)

        assertRoundTrips(wait)
        assertRoundTrips(wait.copy(condition = WaitCondition.Holds(save, ElementCheck.HasValue("1", TextMatch.EXACT))))
    }

    @Test
    fun `rejects a holds condition with an exists check`() {
        val condition = """{"kind":"holds","target":$SAVE_TARGET,"check":{"kind":"exists"}}"""
        val line = waitLine(condition)

        assertTrue(rejectionOf(line).contains("check"))
    }

    @Test
    fun `rejects a holds condition with a gone check`() {
        val condition = """{"kind":"holds","target":$SAVE_TARGET,"check":{"kind":"gone"}}"""
        val line = waitLine(condition)

        assertTrue(rejectionOf(line).contains("check"))
    }

    @Test
    fun `rejects coordinates in find and assert`() {
        val find = """$ENVELOPE"command":"find","target":$POINT_TARGET}"""
        val assert = """$ENVELOPE"command":"assert","target":$POINT_TARGET,"check":{"kind":"exists"}}"""

        assertTrue(rejectionOf(find).contains("not coordinates"))
        assertTrue(rejectionOf(assert).contains("not coordinates"))
    }

    @Test
    fun `rejects a value check with a pattern that does not compile`() {
        val check = """{"kind":"value","text":"(","match":"regex"}"""
        val line = """$ENVELOPE"command":"assert","target":$SAVE_TARGET,"check":$check}"""

        assertTrue(rejectionOf(line).contains("does not compile"))
    }

    @Test
    fun `rejects an unknown check kind`() {
        val line = """$ENVELOPE"command":"assert","target":$SAVE_TARGET,"check":{"kind":"sparkles"}}"""

        assertTrue(rejectionOf(line).contains("unknown check"))
    }

    @Test
    fun `rejects an unknown state in a state check`() {
        val check = """{"kind":"state","state":"dizzy","isExpected":true}"""
        val line = """$ENVELOPE"command":"assert","target":$SAVE_TARGET,"check":$check}"""

        assertTrue(rejectionOf(line).contains("state"))
    }
}
