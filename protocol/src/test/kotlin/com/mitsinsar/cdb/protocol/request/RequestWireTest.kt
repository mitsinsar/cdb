package com.mitsinsar.cdb.protocol.request

import com.mitsinsar.cdb.protocol.DecodeResult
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

    @Test
    fun `round-trips a type command with target and clear`() {
        val command =
            Command.Type("hello", TapTarget.ByTag("name_field", index = null), WindowSelector.ByIndex(0), clear = true)

        val expected =
            """$ENVELOPE"command":"type","text":"hello","target":{"kind":"tag","tag":"name_field"},""" +
                """"window":{"index":0},"clear":true}"""
        assertEquals(expected, encoded(command))
        assertEquals(DecodeResult.Decoded(Request(7L, "secret", 1, command)), RequestCodec.decode(expected))
    }

    @Test
    fun `writes a type command without clear when false`() {
        val expected = """$ENVELOPE"command":"type","text":"hello"}"""

        assertEquals(expected, encoded(Command.Type("hello", target = null, window = null)))
        assertEquals(
            DecodeResult.Decoded(Request(7L, "secret", 1, Command.Type("hello", null, null))),
            RequestCodec.decode(expected),
        )
    }

    @Test
    fun `accepts an empty text when clearing`() {
        val command = Command.Type("", target = null, window = null, clear = true)

        val expected = """$ENVELOPE"command":"type","text":"","clear":true}"""
        assertEquals(DecodeResult.Decoded(Request(7L, "secret", 1, command)), RequestCodec.decode(expected))
    }

    @Test
    fun `rejects an empty text without clearing`() {
        val reason = (RequestCodec.decode("""$ENVELOPE"command":"type","text":""}""") as DecodeResult.Rejected).reason

        assertTrue("text" in reason, reason)
    }

    @Test
    fun `rejects a type command targeting coordinates`() {
        val line = """$ENVELOPE"command":"type","text":"a","target":{"kind":"at","x":1,"y":2}}"""

        val reason = (RequestCodec.decode(line) as DecodeResult.Rejected).reason

        assertTrue("target" in reason, reason)
    }

    @Test
    fun `round-trips a key sequence with modifiers`() {
        val keys =
            listOf(
                KeyPress(KeyName.A, setOf(KeyModifier.META, KeyModifier.SHIFT)),
                KeyPress(KeyName.DIGIT_5),
                KeyPress(KeyName.PAGE_DOWN),
                KeyPress(KeyName.F12, setOf(KeyModifier.CTRL, KeyModifier.ALT)),
            )
        val command = Command.Key(keys, TapTarget.ByText("Name", TextMatch.EXACT, index = null), window = null)

        val expected =
            """$ENVELOPE"command":"key","keys":[{"key":"a","modifiers":["shift","meta"]},{"key":"5"},""" +
                """{"key":"page_down"},{"key":"f12","modifiers":["ctrl","alt"]}],""" +
                """"target":{"kind":"text","text":"Name","match":"exact"}}"""
        assertEquals(expected, encoded(command))
        assertEquals(DecodeResult.Decoded(Request(7L, "secret", 1, command)), RequestCodec.decode(expected))
    }

    @Test
    fun `round-trips every key name`() {
        val command = Command.Key(KeyName.entries.map { key -> KeyPress(key) }, target = null, window = null)
        val request = Request(7L, "secret", 1, command)

        val decoded = RequestCodec.decode(RequestCodec.encode(request))

        assertEquals(DecodeResult.Decoded(request), decoded)
    }

    @Test
    fun `gives every key name its own wire text`() {
        val wireTexts = KeyName.entries.map { key -> key.wireText() }

        assertEquals(KeyName.entries.size, wireTexts.toSet().size, "Wire texts: $wireTexts")
    }

    @Test
    fun `rejects an unknown key name`() {
        val line = """$ENVELOPE"command":"key","keys":[{"key":"hyper"}]}"""

        val reason = (RequestCodec.decode(line) as DecodeResult.Rejected).reason

        assertTrue("hyper" in reason, reason)
    }

    @Test
    fun `rejects an unknown key modifier`() {
        val line = """$ENVELOPE"command":"key","keys":[{"key":"a","modifiers":["super"]}]}"""

        val reason = (RequestCodec.decode(line) as DecodeResult.Rejected).reason

        assertTrue("super" in reason, reason)
    }

    @Test
    fun `rejects a key command with no keys`() {
        val reason = (RequestCodec.decode("""$ENVELOPE"command":"key","keys":[]}""") as DecodeResult.Rejected).reason

        assertTrue("keys" in reason, reason)
    }

    @Test
    fun `rejects a key command targeting coordinates`() {
        val line = """$ENVELOPE"command":"key","keys":[{"key":"a"}],"target":{"kind":"at","x":1,"y":2}}"""

        val reason = (RequestCodec.decode(line) as DecodeResult.Rejected).reason

        assertTrue("target" in reason, reason)
    }
}
