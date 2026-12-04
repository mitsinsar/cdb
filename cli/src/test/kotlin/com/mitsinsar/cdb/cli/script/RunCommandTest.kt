package com.mitsinsar.cdb.cli.script

import com.mitsinsar.cdb.cli.ExitCode
import com.mitsinsar.cdb.cli.step.MISSPELLED_SAVE
import com.mitsinsar.cdb.cli.step.SentCommand
import com.mitsinsar.cdb.cli.step.TAPPED_SAVE
import com.mitsinsar.cdb.client.writePortFile
import com.mitsinsar.cdb.protocol.request.Command
import com.mitsinsar.cdb.protocol.request.TapTarget
import com.mitsinsar.cdb.protocol.request.TextMatch
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.io.TempDir
import java.nio.file.Path

class RunCommandTest {
    @TempDir
    lateinit var home: Path

    @TempDir
    lateinit var folder: Path

    private val harness by lazy { RunCommandHarness(home, folder) }

    @Test
    fun `prints each step's place on stderr and a summary on stdout`() {
        writePortFile(home, NOTES)
        val script = harness.script("login.cdb", "# Save twice", "tap Save", "", "tap Save --contains")

        val result = harness.run(script)

        assertEquals(ExitCode.DONE.value, result.statusCode)
        assertEquals("$script:2  tap Save\n$script:4  tap Save --contains\n", result.stderr)
        assertEquals("$TAPPED_SAVE${TAPPED_SAVE}Ran 2 steps from $script in 6.0s.\n", result.stdout)
    }

    @Test
    fun `takes --wait in a run script step`() {
        writePortFile(home, NOTES)
        val script = harness.script("login.cdb", "tap Save --wait 5s")

        harness.run(script)

        val tap =
            Command.Tap(
                TapTarget.ByText("Save", TextMatch.EXACT, index = null),
                window = null,
                targetWaitMs = 5_000,
            )
        assertEquals(listOf(SentCommand("Notes", tap)), harness.agent.sent)
    }

    @Test
    fun `prints the stopped line and exits with the step's code`() {
        writePortFile(home, NOTES)
        val script = harness.script("login.cdb", "tap Save", "tap $MISSPELLED_SAVE", "tap Save")

        val result = harness.run(script)

        assertEquals(ExitCode.CHECK_FAILED.value, result.statusCode)
        val stopped =
            "Stopped at $script:2, step 2 of 3: exit 1, the check failed: no match, several matches, or a timeout.\n"
        assertEquals(stopped, result.stderr.lines().last { line -> line.isNotEmpty() } + "\n")
        assertEquals(2, harness.agent.sent.size)
    }

    @Test
    fun `names cdb's own error in the stopped line when a step crashes cdb`() {
        val script = harness.script("login.cdb", "crash")

        val result = harness.run(script)

        assertEquals(ExitCode.AGENT_ERROR.value, result.statusCode)
        val stopped =
            "Stopped at $script:1, step 1 of 1: exit 4, " +
                "the cdb agent in the app, or cdb inside run or shell, hit an internal error.\n"
        assertEquals(stopped, result.stderr.lines().last { line -> line.isNotEmpty() } + "\n")
    }

    @Test
    fun `lets a step's own app win over run's`() {
        writePortFile(home, NOTES)
        writePortFile(home, MAIL)
        val script = harness.script("login.cdb", "tap Save", "tap Save -a Mail")

        harness.run(script, "-a", "Notes")

        assertEquals(listOf("Notes", "Mail"), harness.agent.sent.map { sent -> sent.app })
    }
}
