package com.mitsinsar.cdb.cli.gesture

import com.mitsinsar.cdb.cli.ExitCode
import com.mitsinsar.cdb.cli.GestureText
import com.mitsinsar.cdb.cli.dump.sampleNode
import com.mitsinsar.cdb.protocol.request.Command
import com.mitsinsar.cdb.protocol.request.DEFAULT_TARGET_WAIT_MS
import com.mitsinsar.cdb.protocol.request.LONG_PRESS_DEFAULT_MS
import com.mitsinsar.cdb.protocol.request.LONG_PRESS_MAX_MS
import com.mitsinsar.cdb.protocol.request.LONG_PRESS_MIN_MS
import com.mitsinsar.cdb.protocol.request.TapTarget
import com.mitsinsar.cdb.protocol.request.TextMatch
import com.mitsinsar.cdb.protocol.response.CommandResult
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.io.TempDir
import java.nio.file.Path

class LongPressCommandTest {
    @TempDir
    lateinit var home: Path

    private val photo = sampleNode(name = "Photo")
    private val harness by lazy { GestureCommandHarness(home, { runner -> LongPressCommand(runner, NO_PROGRESS) }) }

    @Test
    fun `holds for the default time and prints the long-pressed node`() {
        val run = harness.run(listOf("long-press", "Photo")) { answered(CommandResult.LongPressed(photo)) }

        val target = TapTarget.ByText("Photo", TextMatch.EXACT, index = null)
        assertEquals(
            listOf(
                Command.LongPress(target, window = null, LONG_PRESS_DEFAULT_MS, targetWaitMs = DEFAULT_TARGET_WAIT_MS),
            ),
            run.sent,
        )
        assertEquals("Long-pressed push button \"Photo\" at 60.25,40\n", run.result.stdout)
    }

    @Test
    fun `sends the hold that is given`() {
        val run =
            harness.run(listOf("long-press", "--tag", "photo", "--hold", "1500ms")) {
                answered(CommandResult.LongPressed(photo))
            }

        assertEquals(
            listOf(
                Command.LongPress(
                    TapTarget.ByTag("photo", index = null),
                    null,
                    1_500L,
                    targetWaitMs = DEFAULT_TARGET_WAIT_MS,
                ),
            ),
            run.sent,
        )
    }

    @Test
    fun `sends the wait that is given with a long press`() {
        val run =
            harness.run(listOf("long-press", "Photo", "--wait", "4s")) { answered(CommandResult.LongPressed(photo)) }

        val target = TapTarget.ByText("Photo", TextMatch.EXACT, index = null)
        assertEquals(listOf(Command.LongPress(target, null, LONG_PRESS_DEFAULT_MS, targetWaitMs = 4_000)), run.sent)
    }

    @Test
    fun `refuses a hold below 600 ms`() {
        val run =
            harness.run(
                listOf("long-press", "Photo", "--hold", "500ms"),
            ) { answered(CommandResult.LongPressed(photo)) }

        assertEquals(ExitCode.BAD_USAGE.value, run.result.statusCode)
        val message = GestureText.holdOutOfRange(LONG_PRESS_MIN_MS, LONG_PRESS_MAX_MS)
        assertTrue(run.result.stderr.contains(message), "Stderr: ${run.result.stderr}")
        assertEquals(emptyList<Command>(), run.sent)
    }

    @Test
    fun `long presses a numbered element`() {
        val markHarness =
            GestureCommandHarness(
                home,
                { runner -> LongPressCommand(runner, NO_PROGRESS) },
                MARK_INFO,
            ).also { it.rememberMarks(TWELVE_MARKS) }

        val run = markHarness.run(listOf("long-press", "--mark", "12")) { answered(CommandResult.LongPressed(photo)) }

        val expected =
            Command.LongPress(
                TapTarget.ByMark(12, SAVE_ELEMENT),
                null,
                LONG_PRESS_DEFAULT_MS,
                targetWaitMs = DEFAULT_TARGET_WAIT_MS,
            )
        assertEquals(listOf<Command>(expected), run.sent)
    }
}
