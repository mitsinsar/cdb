package com.mitsinsar.cdb.cli.wait

import com.mitsinsar.cdb.cli.ExitCode
import com.mitsinsar.cdb.cli.WaitRefusalText
import com.mitsinsar.cdb.cli.gesture.SAVE_ELEMENT
import com.mitsinsar.cdb.cli.gesture.TWELVE_MARKS
import com.mitsinsar.cdb.client.writePortFile
import com.mitsinsar.cdb.protocol.request.Command
import com.mitsinsar.cdb.protocol.request.TapTarget
import com.mitsinsar.cdb.protocol.request.WaitCondition
import com.mitsinsar.cdb.protocol.response.AgentError
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.io.TempDir
import java.nio.file.Path

class WaitNumberedTest {
    @TempDir
    lateinit var home: Path

    private val harness by lazy { WaitCommandHarness(home) }

    @Test
    fun `waits for a numbered element to go`() {
        harness.rememberTwelveMarks()

        harness.run(listOf("wait", "--mark", "12", "--gone")) { harness.answered(harness.waitedGone()) }

        val gone = WaitCondition.Gone(TapTarget.ByMark(12, SAVE_ELEMENT))
        assertEquals(
            listOf(Command.Wait(gone, window = null, 10_000, pollMs = 100, quietForMs = 300)),
            harness.sentWaits,
        )
    }

    @Test
    fun `names a numbered element when it gives up`() {
        harness.rememberTwelveMarks()
        val timeout = AgentError.Timeout("Timed out after 10.0s", isWaitExpired = true)

        val result = harness.run(listOf("wait", "--mark", "12", "--gone")) { harness.failed(timeout) }

        assertEquals(ExitCode.CHECK_FAILED.value, result.statusCode)
        val expected =
            "Gave up after 10s waiting for element 12 (push button \"Save\") to disappear from Notes (pid 101).\n"
        assertEquals(expected, result.stderr)
    }

    @Test
    fun `refuses a number with idle`() {
        harness.rememberTwelveMarks()

        val result = harness.run(listOf("wait", "--mark", "12", "--idle")) { harness.answered(harness.waitedGone()) }

        assertEquals(ExitCode.BAD_USAGE.value, result.statusCode)
        assertTrue(result.stderr.contains(WaitRefusalText.idleTakesNoSelector(WAIT_FLAGS)), "Stderr: ${result.stderr}")
        assertEquals(emptyList<Command.Wait>(), harness.sentWaits)
    }

    @Test
    fun `exits three when the agent has no numbers`() {
        writePortFile(home, harness.notes)
        harness.marks.save(harness.notes, TWELVE_MARKS)

        val result = harness.run(listOf("wait", "--mark", "12")) { harness.answered(harness.waitedGone()) }

        assertEquals(ExitCode.NO_APP.value, result.statusCode)
        val refusal = "The agent in Notes (pid 101) is older and doesn't support --mark; relaunch it with cdb launch\n"
        assertEquals(refusal, result.stderr)
        assertEquals(emptyList<Command.Wait>(), harness.sentWaits)
    }
}
