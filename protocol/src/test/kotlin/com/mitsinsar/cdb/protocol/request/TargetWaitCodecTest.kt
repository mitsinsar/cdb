package com.mitsinsar.cdb.protocol.request

import com.mitsinsar.cdb.protocol.DecodeResult
import com.mitsinsar.cdb.protocol.ProtocolVersion
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

private const val WAIT_FIELD_SUFFIX = ""","targetWaitMs":"""

class TargetWaitCodecTest {
    private val save = TapTarget.ByText("Save", TextMatch.EXACT, index = null)
    private val list = TapTarget.ByTag("list", index = null)
    private val keys = listOf(KeyPress(KeyName.A))

    private val waitingCommands: Map<String, (Long) -> Command> =
        mapOf(
            "tap" to { waitMs -> Command.Tap(save, window = null, targetWaitMs = waitMs) },
            "doubleTap" to { waitMs -> Command.DoubleTap(save, window = null, targetWaitMs = waitMs) },
            "rightClick" to { waitMs -> Command.RightClick(save, window = null, targetWaitMs = waitMs) },
            "hover" to { waitMs -> Command.Hover(save, window = null, targetWaitMs = waitMs) },
            "longPress" to { waitMs -> Command.LongPress(save, null, holdMs = 1_000L, targetWaitMs = waitMs) },
            "drag" to { waitMs -> Command.Drag(save, list, null, 10, 300L, targetWaitMs = waitMs) },
            "scroll" to { waitMs -> Command.Scroll(list, null, ScrollDirection.DOWN, 3, targetWaitMs = waitMs) },
            "scrollTo" to { waitMs -> Command.ScrollTo(save, window = null, targetWaitMs = waitMs) },
            "type" to { waitMs -> Command.Type("text", save, window = null, targetWaitMs = waitMs) },
            "key" to { waitMs -> Command.Key(keys, save, window = null, targetWaitMs = waitMs) },
            "paste" to { waitMs -> Command.Paste("text", save, null, restore = true, targetWaitMs = waitMs) },
        )

    private fun request(command: Command) =
        Request(id = 7L, token = "secret", protocolVersion = ProtocolVersion.CURRENT, command = command)

    private fun encode(command: Command): String = RequestCodec.encode(request(command))

    private fun withWaitField(
        command: Command,
        value: String,
    ): String = encode(command).removeSuffix("}") + WAIT_FIELD_SUFFIX + value + "}"

    private fun rejectionOf(line: String): String = (RequestCodec.decode(line) as DecodeResult.Rejected).reason

    @Test
    fun `round-trips the target wait of every waiting command`() {
        waitingCommands.forEach { (name, build) ->
            val command = build(2_500L)

            val decoded = RequestCodec.decode(encode(command))

            assertEquals(DecodeResult.Decoded(request(command)), decoded, name)
            assertTrue(encode(command).contains("\"targetWaitMs\":2500"), name)
        }
    }

    @Test
    fun `omits a zero target wait`() {
        waitingCommands.forEach { (name, build) ->
            assertFalse(encode(build(0L)).contains("targetWaitMs"), name)
        }
    }

    @Test
    fun `reads a command without a target wait as not waiting`() {
        waitingCommands.forEach { (name, build) ->
            val decoded = RequestCodec.decode(encode(build(0L)))

            assertEquals(DecodeResult.Decoded(request(build(0L))), decoded, name)
        }
    }

    @Test
    fun `accepts a target wait of exactly the maximum`() {
        waitingCommands.forEach { (name, build) ->
            val command = build(TARGET_WAIT_MAX_MS)

            assertEquals(DecodeResult.Decoded(request(command)), RequestCodec.decode(encode(command)), name)
        }
    }

    @Test
    fun `rejects a negative target wait`() {
        waitingCommands.forEach { (name, build) ->
            val reason = rejectionOf(withWaitField(build(0L), "-1"))

            assertTrue(reason.contains("targetWaitMs"), "$name: $reason")
        }
    }

    @Test
    fun `rejects a target wait above 60000`() {
        waitingCommands.forEach { (name, build) ->
            val reason = rejectionOf(withWaitField(build(0L), "60001"))

            assertTrue(reason.contains("targetWaitMs"), "$name: $reason")
        }
    }

    @Test
    fun `rejects a target wait that is not an integer`() {
        waitingCommands.forEach { (name, build) ->
            val reason = rejectionOf(withWaitField(build(0L), "1.5"))

            assertTrue(reason.contains("targetWaitMs"), "$name: $reason")
        }
    }
}
