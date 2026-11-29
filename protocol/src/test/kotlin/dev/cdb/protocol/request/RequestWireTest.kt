package dev.cdb.protocol.request

import dev.cdb.protocol.DecodeResult
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

private const val ENVELOPE = """{"id":7,"token":"secret","protocolVersion":1,"""

class RequestWireTest {
    private fun encoded(command: Command): String =
        RequestCodec.encode(Request(id = 7L, token = "secret", protocolVersion = 1, command = command))

    @Test
    fun `writes an info request beside the envelope`() {
        assertEquals("""$ENVELOPE"command":"info"}""", encoded(Command.Info))
    }

    @Test
    fun `writes a dump request without a window`() {
        assertEquals("""$ENVELOPE"command":"dump"}""", encoded(Command.Dump(window = null)))
    }

    @Test
    fun `writes a dump request with a window title`() {
        val expected = """$ENVELOPE"command":"dump","window":{"title":"Main"}}"""

        assertEquals(expected, encoded(Command.Dump(WindowSelector.ByTitle("Main"))))
    }

    @Test
    fun `writes a tap by text with its match index and window`() {
        val target = TapTarget.ByText("Save", TextMatch.CONTAINS, index = 2)

        val expected =
            """$ENVELOPE"command":"tap","target":{"kind":"text","text":"Save","match":"contains","index":2},""" +
                """"window":{"index":1}}"""
        assertEquals(expected, encoded(Command.Tap(target, WindowSelector.ByIndex(1))))
    }

    @Test
    fun `writes a tap by exact text without an index`() {
        val target = TapTarget.ByText("Save", TextMatch.EXACT, index = null)

        val expected = """$ENVELOPE"command":"tap","target":{"kind":"text","text":"Save","match":"exact"}}"""
        assertEquals(expected, encoded(Command.Tap(target, window = null)))
    }

    @Test
    fun `writes a tap by tag with its index`() {
        val target = TapTarget.ByTag("save_button", index = 0)

        val expected = """$ENVELOPE"command":"tap","target":{"kind":"tag","tag":"save_button","index":0}}"""
        assertEquals(expected, encoded(Command.Tap(target, window = null)))
    }

    @Test
    fun `writes a tap at window coordinates`() {
        val expected = """$ENVELOPE"command":"tap","target":{"kind":"at","x":12.5,"y":30}}"""

        assertEquals(expected, encoded(Command.Tap(TapTarget.At(x = 12.5, y = 30.0), window = null)))
    }

    @Test
    fun `writes a screenshot request with a window`() {
        val expected = """$ENVELOPE"command":"screenshot","window":{"title":"Main"}}"""

        assertEquals(expected, encoded(Command.Screenshot(WindowSelector.ByTitle("Main"))))
    }

    @Test
    fun `round-trips every wait condition`() {
        val target = TapTarget.ByTag("save_button", index = null)
        val targetJson = """{"kind":"tag","tag":"save_button"}"""
        val conditions =
            mapOf(
                WaitCondition.Appears(target) to """{"kind":"appears","target":$targetJson}""",
                WaitCondition.Gone(target) to """{"kind":"gone","target":$targetJson}""",
                WaitCondition.Changes(target) to """{"kind":"changes","target":$targetJson}""",
                WaitCondition.Idle to """{"kind":"idle"}""",
            )

        conditions.forEach { (condition, conditionJson) -> assertWaitRoundTrip(condition, conditionJson) }
    }

    private fun assertWaitRoundTrip(
        condition: WaitCondition,
        conditionJson: String,
    ) {
        val command =
            Command.Wait(
                condition = condition,
                window = WindowSelector.ByIndex(0),
                timeoutMs = 5_000L,
                pollMs = 100L,
                quietForMs = 300L,
            )
        val expected =
            """$ENVELOPE"command":"wait","condition":$conditionJson,"window":{"index":0},""" +
                """"timeoutMs":5000,"pollMs":100,"quietForMs":300}"""
        assertEquals(expected, encoded(command))
        val decoded = RequestCodec.decode(expected)
        assertEquals(DecodeResult.Decoded(Request(7L, "secret", 1, command)), decoded)
    }

    @Test
    fun `rejects a wait condition targeting coordinates`() {
        val line =
            """$ENVELOPE"command":"wait","condition":{"kind":"appears","target":{"kind":"at","x":1,"y":2}},""" +
                """"timeoutMs":5000,"pollMs":100,"quietForMs":300}"""

        val reason = (RequestCodec.decode(line) as DecodeResult.Rejected).reason

        assertTrue("condition.target" in reason, reason)
    }
}
