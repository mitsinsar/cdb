package com.mitsinsar.cdb.cli.state

import com.mitsinsar.cdb.cli.ExitCode
import com.mitsinsar.cdb.cli.cdbCommand
import com.mitsinsar.cdb.cli.step.StepCheck
import com.mitsinsar.cdb.cli.step.StepCheckResult
import com.mitsinsar.cdb.cli.window.CommandTestHarness
import com.mitsinsar.cdb.cli.window.CommandTestRun
import com.mitsinsar.cdb.cli.window.WINDOW_INFO
import com.mitsinsar.cdb.cli.window.answered
import com.mitsinsar.cdb.cli.window.failed
import com.mitsinsar.cdb.client.allAliveAppDirectory
import com.mitsinsar.cdb.protocol.json.JsonBoolean
import com.mitsinsar.cdb.protocol.json.JsonNumber
import com.mitsinsar.cdb.protocol.json.JsonString
import com.mitsinsar.cdb.protocol.request.COMMAND_STATE
import com.mitsinsar.cdb.protocol.request.Command
import com.mitsinsar.cdb.protocol.request.StateSelection
import com.mitsinsar.cdb.protocol.response.AgentError
import com.mitsinsar.cdb.protocol.response.AppState
import com.mitsinsar.cdb.protocol.response.CommandResult
import com.mitsinsar.cdb.protocol.response.MissingSubject
import com.mitsinsar.cdb.protocol.response.StateFailure
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.io.TempDir
import java.nio.file.Path

private const val BROKEN_EXCEPTION = "java.lang.IllegalStateException: broken on purpose"

private val counter = AppState.Read("counter", JsonNumber(3.0))
private val dialogOpen = AppState.Read("dialogOpen", JsonBoolean(false))
private val lastLink = AppState.Read("lastLink", JsonString("cdbsample://dialog"))
private val broken = AppState.Failed("broken", StateFailure.Threw(BROKEN_EXCEPTION))

class StateCommandTest {
    @TempDir
    lateinit var home: Path

    private val harness by lazy {
        CommandTestHarness(home) { runner -> listOf(StateCommand(runner)) }.apply {
            info = WINDOW_INFO.copy(commands = WINDOW_INFO.commands + COMMAND_STATE)
        }
    }

    @Test
    fun `prints every state aligned`() {
        val run = harness.run(listOf("state")) { answered(states(counter, dialogOpen, lastLink)) }

        val expected = "counter     3\ndialogOpen  false\nlastLink    \"cdbsample://dialog\"\n"
        assertEquals(listOf<Any>(ExitCode.DONE.value, expected, ""), resultOf(run))
        assertEquals(listOf<Command>(Command.ReadState(StateSelection.All)), run.sent)
    }

    @Test
    fun `prints only the value of one state`() {
        val run = harness.run(listOf("state", "counter")) { answered(states(counter)) }

        assertEquals(listOf<Any>(ExitCode.DONE.value, "3\n", ""), resultOf(run))
        assertEquals(listOf<Command>(Command.ReadState(StateSelection.Named("counter"))), run.sent)
    }

    @Test
    fun `prints a failed state on stderr and exits one`() {
        val run = harness.run(listOf("state", "broken")) { answered(states(broken)) }

        val expected =
            "Could not read state \"broken\" in SampleAppKt (pid 4812): its reader threw $BROKEN_EXCEPTION.\n"
        assertEquals(listOf<Any>(ExitCode.CHECK_FAILED.value, "", expected), resultOf(run))
    }

    @Test
    fun `prints the other states when one failed`() {
        val run = harness.run(listOf("state")) { answered(states(counter, broken, dialogOpen)) }

        assertEquals(ExitCode.CHECK_FAILED.value, run.result.statusCode)
        assertEquals("counter     3\ndialogOpen  false\n", run.result.stdout)
    }

    @Test
    fun `prints json with the error of a failed state`() {
        val run = harness.run(listOf("state", "--json")) { answered(states(counter, broken)) }

        val expected =
            """{"states":[{"name":"counter","value":3},""" +
                """{"name":"broken","error":"its reader threw $BROKEN_EXCEPTION"}],"hasHooks":true}""" + "\n"
        assertEquals(expected, run.result.stdout)
        assertEquals(ExitCode.CHECK_FAILED.value, run.result.statusCode)
    }

    @Test
    fun `says the app registers no state and exits zero`() {
        val run = harness.run(listOf("state")) { answered(CommandResult.States(emptyList(), hasHooks = false)) }

        val expected =
            "SampleAppKt (pid 4812) registers no state. An app exposes state with cdb-hooks: see docs/hooks.md.\n"
        assertEquals(listOf<Any>(ExitCode.DONE.value, "", expected), resultOf(run))
    }

    @Test
    fun `exits one with the closest names for an unknown state`() {
        val miss = AgentError.NotFound(listOf("counter"), MissingSubject.STATE)

        val run = harness.run(listOf("state", "countr")) { failed(miss) }

        val expected = "No state \"countr\" in SampleAppKt (pid 4812). Closest: \"counter\"\n"
        assertEquals(listOf<Any>(ExitCode.CHECK_FAILED.value, "", expected), resultOf(run))
    }

    @Test
    fun `says no state is registered for an unknown state in an app without states`() {
        val miss = AgentError.NotFound(emptyList(), MissingSubject.STATE)

        val run = harness.run(listOf("state", "countr")) { failed(miss) }

        val expected = "No state \"countr\" in SampleAppKt (pid 4812): it registers no state with cdb-hooks.\n"
        assertEquals(listOf<Any>(ExitCode.CHECK_FAILED.value, "", expected), resultOf(run))
    }

    @Test
    fun `exits two for an empty state name`() {
        val run = harness.run(listOf("state", "")) { answered(states(counter)) }

        assertEquals(ExitCode.BAD_USAGE.value, run.result.statusCode)
        assertTrue(StateText.EMPTY_NAME in run.result.stderr, "Stderr: ${run.result.stderr}")
        assertEquals(emptyList<Command>(), run.sent)
    }

    @Test
    fun `refuses an agent without the state command`() {
        harness.info = WINDOW_INFO

        val run = harness.run(listOf("state")) { answered(states(counter)) }

        val expected =
            "The agent in SampleAppKt (pid 4812) is older and doesn't support state; relaunch it with cdb launch\n"
        assertEquals(listOf<Any>(ExitCode.NO_APP.value, "", expected), resultOf(run))
        assertEquals(emptyList<Command>(), run.sent)
    }

    @Test
    fun `allows state as a script step`() {
        val result = StepCheck { cdbCommand(allAliveAppDirectory(home)) }.check(listOf("state", "counter"))

        assertEquals(StepCheckResult.Valid("state"), result)
    }

    private fun states(vararg states: AppState): CommandResult.States = CommandResult.States(states.toList(), true)

    private fun resultOf(run: CommandTestRun): List<Any> =
        listOf(run.result.statusCode, run.result.stdout, run.result.stderr)
}
