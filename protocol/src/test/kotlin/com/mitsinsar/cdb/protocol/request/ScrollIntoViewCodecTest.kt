package com.mitsinsar.cdb.protocol.request

import com.mitsinsar.cdb.protocol.DecodeResult
import com.mitsinsar.cdb.protocol.ProtocolVersion
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class ScrollIntoViewCodecTest {
    private val save = TapTarget.ByText("Save", TextMatch.EXACT, index = null)
    private val list = TapTarget.ByTag("list", index = null)
    private val keys = listOf(KeyPress(KeyName.A))

    private val commands: Map<String, (Boolean) -> Command> =
        mapOf(
            "tap" to { isScrolling -> Command.Tap(save, null, scrollIntoView = isScrolling) },
            "doubleTap" to { isScrolling -> Command.DoubleTap(save, null, scrollIntoView = isScrolling) },
            "rightClick" to { isScrolling -> Command.RightClick(save, null, scrollIntoView = isScrolling) },
            "hover" to { isScrolling -> Command.Hover(save, null, scrollIntoView = isScrolling) },
            "longPress" to { isScrolling -> Command.LongPress(save, null, 1_000L, scrollIntoView = isScrolling) },
            "drag" to { isScrolling -> Command.Drag(save, list, null, 10, 300L, scrollIntoView = isScrolling) },
            "type" to { isScrolling -> Command.Type("text", save, null, scrollIntoView = isScrolling) },
            "key" to { isScrolling -> Command.Key(keys, save, null, scrollIntoView = isScrolling) },
            "paste" to { isScrolling -> Command.Paste("text", save, null, true, scrollIntoView = isScrolling) },
        )

    private fun request(command: Command) =
        Request(id = 7L, token = "secret", protocolVersion = ProtocolVersion.CURRENT, command = command)

    private fun encode(command: Command): String = RequestCodec.encode(request(command))

    private fun withField(
        command: Command,
        value: String,
    ): String = encode(command).removeSuffix("}") + ""","scrollIntoView":""" + value + "}"

    @Test
    fun `round-trips a command that does not scroll into view`() {
        commands.forEach { (name, build) ->
            val command = build(false)

            assertEquals(DecodeResult.Decoded(request(command)), RequestCodec.decode(encode(command)), name)
            assertTrue(encode(command).contains("\"scrollIntoView\":false"), name)
        }
    }

    @Test
    fun `omits the flag when the command scrolls into view`() {
        commands.forEach { (name, build) ->
            assertFalse(encode(build(true)).contains("scrollIntoView"), name)
        }
    }

    @Test
    fun `reads a command without the flag as scrolling into view`() {
        commands.forEach { (name, build) ->
            val decoded = RequestCodec.decode(encode(build(true)))

            assertEquals(DecodeResult.Decoded(request(build(true))), decoded, name)
        }
    }

    @Test
    fun `rejects a flag that is not a boolean`() {
        commands.forEach { (name, build) ->
            val rejected = RequestCodec.decode(withField(build(true), "\"no\""))

            assertTrue((rejected as DecodeResult.Rejected).reason.contains("scrollIntoView"), name)
        }
    }
}
