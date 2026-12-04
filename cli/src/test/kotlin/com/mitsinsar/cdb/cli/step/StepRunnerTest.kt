package com.mitsinsar.cdb.cli.step

import com.github.ajalt.clikt.core.CliktCommand
import com.github.ajalt.clikt.core.subcommands
import com.mitsinsar.cdb.cli.CLI_FLAG_NAMES
import com.mitsinsar.cdb.cli.CdbCommand
import com.mitsinsar.cdb.cli.CommandRunner
import com.mitsinsar.cdb.cli.ExitCode
import com.mitsinsar.cdb.cli.RunnerSetup
import com.mitsinsar.cdb.cli.dump.sampleNode
import com.mitsinsar.cdb.cli.gesture.GESTURE_INFO
import com.mitsinsar.cdb.cli.gesture.NO_PROGRESS
import com.mitsinsar.cdb.cli.gesture.PointerGestureCommand
import com.mitsinsar.cdb.cli.gesture.TAP_KIND
import com.mitsinsar.cdb.cli.gesture.answered
import com.mitsinsar.cdb.cli.gesture.failed
import com.mitsinsar.cdb.cli.marks.MemoryMarkStore
import com.mitsinsar.cdb.client.allAliveAppDirectory
import com.mitsinsar.cdb.client.connection.ClientResult
import com.mitsinsar.cdb.client.samplePortFile
import com.mitsinsar.cdb.client.writePortFile
import com.mitsinsar.cdb.protocol.request.Command
import com.mitsinsar.cdb.protocol.request.DEFAULT_TARGET_WAIT_MS
import com.mitsinsar.cdb.protocol.request.TapTarget
import com.mitsinsar.cdb.protocol.request.TextMatch
import com.mitsinsar.cdb.protocol.response.AgentError
import com.mitsinsar.cdb.protocol.response.CommandResult
import com.mitsinsar.cdb.protocol.response.CommandResultCodec
import com.mitsinsar.cdb.protocol.response.MissingSubject
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertThrows
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.io.TempDir
import java.nio.file.Path

private const val STEP_DURATION_MS = 40L

private class ThrowingCommand : CliktCommand(name = "boom") {
    override fun run() {
        error("the command broke")
    }
}

private class InterruptedCommand : CliktCommand(name = "interrupted") {
    override fun run(): Unit = throw InterruptedException("cancelled")
}

class StepRunnerTest {
    @TempDir
    lateinit var home: Path

    private val notes = samplePortFile(pid = 101, name = "Notes")
    private val mail = samplePortFile(pid = 202, name = "Mail")
    private val settings = sampleNode(name = "Settings")
    private val sentTo = mutableListOf<String>()
    private val sentTaps = mutableListOf<Command.Tap>()
    private var tapAnswer: ClientResult = answered(CommandResult.Tapped(settings))
    private var nowMs = 0L

    @Test
    fun `exits zero when the command succeeds`() {
        writePortFile(home, notes)

        val outcome = run(listOf("tap", "Settings"))

        assertEquals(ExitCode.DONE.value, outcome.exitCode)
    }

    @Test
    fun `returns the exit code of the command`() {
        writePortFile(home, notes)
        tapAnswer = failed(AgentError.NotFound(listOf("Settings"), MissingSubject.ELEMENT))

        val outcome = run(listOf("tap", "Setings"))

        assertEquals(ExitCode.CHECK_FAILED.value, outcome.exitCode)
    }

    @Test
    fun `returns two for a usage error and prints its help`() {
        val outcome = run(listOf("tap", "--att", "1,2"))

        assertEquals(ExitCode.BAD_USAGE.value, outcome.exitCode)
        assertEquals("Usage: cdb tap [<options>] [<text>]", outcome.stderrLines.first())
        assertTrue(outcome.stderrLines.last().startsWith("Error: no such option --att."), "${outcome.stderrLines}")
    }

    @Test
    fun `returns zero for help`() {
        val outcome = run(listOf("tap", "--help"))

        assertEquals(ExitCode.DONE.value, outcome.exitCode)
        assertEquals("Usage: cdb tap [<options>] [<text>]", outcome.stdoutLines.first())
    }

    @Test
    fun `returns four and the stack trace when the command throws`() {
        val runner = StepRunner({ CdbCommand().subcommands(ThrowingCommand()) }, ::advanceClock)

        val outcome = runner.run(StepRequest(listOf("boom"), app = null, isJson = false), CapturingEcho())

        assertEquals(ExitCode.AGENT_ERROR.value, outcome.exitCode)
        assertEquals("java.lang.IllegalStateException: the command broke", outcome.stderrLines.first())
        assertTrue(outcome.stderrLines[1].trimStart().startsWith("at "), "${outcome.stderrLines}")
    }

    @Test
    fun `lets an interruption end the caller instead of becoming exit four`() {
        val runner = StepRunner({ CdbCommand().subcommands(InterruptedCommand()) }, ::advanceClock)

        assertThrows(InterruptedException::class.java) {
            runner.run(StepRequest(listOf("interrupted"), app = null, isJson = false), CapturingEcho())
        }
    }

    @Test
    fun `passes the app to the command`() {
        writePortFile(home, notes)
        writePortFile(home, mail)

        run(listOf("tap", "Settings"), app = "Mail")

        assertEquals(listOf("Mail"), sentTo)
    }

    @Test
    fun `lets the step's own app win`() {
        writePortFile(home, notes)
        writePortFile(home, mail)

        run(listOf("tap", "Settings", "-a", "Notes"), app = "Mail")

        assertEquals(listOf("Notes"), sentTo)
    }

    @Test
    fun `runs the command with json`() {
        writePortFile(home, notes)

        val outcome = run(listOf("tap", "Settings"), isJson = true)

        assertEquals(listOf(CommandResultCodec.encode(CommandResult.Tapped(settings))), outcome.stdoutLines)
    }

    @Test
    fun `captures stdout and stderr lines`() {
        writePortFile(home, notes)
        writePortFile(home, mail)

        val tapped = run(listOf("tap", "Settings"), app = "Notes")
        val ambiguous = run(listOf("tap", "Settings"))

        assertEquals(listOf("Tapped push button \"Settings\" at 60.25,40"), tapped.stdoutLines)
        assertEquals(emptyList<String>(), tapped.stderrLines)
        assertEquals(emptyList<String>(), ambiguous.stdoutLines)
        assertTrue(ambiguous.stderrLines.isNotEmpty(), "${ambiguous.stderrLines}")
    }

    @Test
    fun `reports no lines when the output is passed through`() {
        writePortFile(home, notes)
        val passed = mutableListOf<String>()

        val outcome = stepRunner().run(request(listOf("tap", "Settings"))) { message, _ -> passed += message }

        assertEquals(listOf("Tapped push button \"Settings\" at 60.25,40\n"), passed)
        assertEquals(StepOutcome(ExitCode.DONE.value, emptyList(), emptyList(), STEP_DURATION_MS), outcome)
    }

    @Test
    fun `flushes the echo before reading its lines`() {
        writePortFile(home, notes)
        val echo = FlushRecordingEcho()

        val outcome = stepRunner().run(request(listOf("tap", "Settings")), echo)

        assertEquals(listOf(FLUSHED_LINE), outcome.stdoutLines)
    }

    @Test
    fun `measures the step with the clock`() {
        writePortFile(home, notes)

        val outcome = run(listOf("tap", "Settings"))

        assertEquals(STEP_DURATION_MS, outcome.durationMs)
    }

    @Test
    fun `keeps no state between two steps`() {
        writePortFile(home, notes)
        val runner = stepRunner()

        runner.run(request(listOf("tap", "Settings", "--contains")), CapturingEcho())
        runner.run(request(listOf("tap", "Save")), CapturingEcho())

        val expected =
            listOf(
                Command.Tap(
                    TapTarget.ByText("Settings", TextMatch.CONTAINS, index = null),
                    null,
                    targetWaitMs = DEFAULT_TARGET_WAIT_MS,
                ),
                Command.Tap(
                    TapTarget.ByText("Save", TextMatch.EXACT, index = null),
                    null,
                    targetWaitMs = DEFAULT_TARGET_WAIT_MS,
                ),
            )
        assertEquals(expected, sentTaps)
    }

    private fun run(
        words: List<String>,
        app: String? = null,
        isJson: Boolean = false,
    ): StepOutcome = stepRunner().run(StepRequest(words, app, isJson), CapturingEcho())

    private fun request(words: List<String>) = StepRequest(words, app = null, isJson = false)

    private fun stepRunner() =
        StepRunner(
            { CdbCommand().subcommands(PointerGestureCommand(fakeRunner(), TAP_KIND, NO_PROGRESS)) },
            ::advanceClock,
        )

    private fun advanceClock(): Long {
        val current = nowMs
        nowMs += STEP_DURATION_MS
        return current
    }

    private fun fakeRunner() =
        CommandRunner(RunnerSetup(allAliveAppDirectory(home), CLI_FLAG_NAMES, MemoryMarkStore())) { app, command, _ ->
            when (command) {
                is Command.Tap -> {
                    sentTo += app.name
                    sentTaps += command
                    tapAnswer
                }

                else -> {
                    answered(GESTURE_INFO)
                }
            }
        }
}
