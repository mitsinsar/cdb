package com.mitsinsar.cdb.cli.open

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
import com.mitsinsar.cdb.protocol.request.COMMAND_OPEN
import com.mitsinsar.cdb.protocol.request.COMMAND_ROUTES
import com.mitsinsar.cdb.protocol.request.Command
import com.mitsinsar.cdb.protocol.request.OpenTarget
import com.mitsinsar.cdb.protocol.response.AgentError
import com.mitsinsar.cdb.protocol.response.CommandResult
import com.mitsinsar.cdb.protocol.response.FailedHook
import com.mitsinsar.cdb.protocol.response.MissingSubject
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.io.TempDir
import java.nio.file.Path

private const val NO_ACCOUNT = "java.lang.IllegalStateException: no account"

class OpenCommandTest {
    @TempDir
    lateinit var home: Path

    private val harness by lazy {
        CommandTestHarness(home) { runner -> listOf(OpenCommand(runner)) }.apply {
            info = WINDOW_INFO.copy(commands = WINDOW_INFO.commands + listOf(COMMAND_ROUTES, COMMAND_OPEN))
        }
    }

    @Test
    fun `prints the routes and links`() {
        val routes = CommandResult.Routes(listOf("dialog", "settings"), handlesLinks = true, hasHooks = true)

        val run = harness.run(listOf("open")) { answered(routes) }

        val expected = "route  dialog\nroute  settings\nlinks  handled by the app\n"
        assertEquals(listOf<Any>(ExitCode.DONE.value, expected, ""), resultOf(run))
        assertEquals(listOf<Command>(Command.ListRoutes), run.sent)
    }

    @Test
    fun `prints json for the routes and links`() {
        val routes = CommandResult.Routes(listOf("dialog"), handlesLinks = false, hasHooks = true)

        val run = harness.run(listOf("open", "--json")) { answered(routes) }

        assertEquals("""{"routes":["dialog"],"handlesLinks":false,"hasHooks":true}""" + "\n", run.result.stdout)
    }

    @Test
    fun `says the app registers nothing and exits zero`() {
        val routes = CommandResult.Routes(emptyList(), handlesLinks = false, hasHooks = false)

        val run = harness.run(listOf("open")) { answered(routes) }

        val expected =
            "SampleAppKt (pid 4812) registers no routes and no link handler. " +
                "An app adds them with cdb-hooks: see docs/hooks.md.\n"
        assertEquals(listOf<Any>(ExitCode.DONE.value, "", expected), resultOf(run))
    }

    @Test
    fun `prints what it opened with its parameters`() {
        val run = harness.run(listOf("open", "settings", "tab=privacy")) { answered(CommandResult.Opened) }

        val expected = "Opened settings (tab=privacy) in SampleAppKt (pid 4812).\n"
        assertEquals(listOf<Any>(ExitCode.DONE.value, expected, ""), resultOf(run))
        val route = OpenTarget.Route("settings", mapOf("tab" to "privacy"))
        assertEquals(listOf<Command>(Command.Open(route)), run.sent)
    }

    @Test
    fun `prints what it opened without parameters`() {
        val run = harness.run(listOf("open", "cdbsample://dialog")) { answered(CommandResult.Opened) }

        assertEquals("Opened cdbsample://dialog in SampleAppKt (pid 4812).\n", run.result.stdout)
        assertEquals(listOf<Command>(Command.Open(OpenTarget.Link("cdbsample://dialog"))), run.sent)
    }

    @Test
    fun `prints json for a route and for a link`() {
        val route = harness.run(listOf("open", "settings", "tab=privacy", "--json")) { answered(CommandResult.Opened) }
        val link = harness.run(listOf("open", "cdbsample://dialog", "--json")) { answered(CommandResult.Opened) }

        val expected =
            listOf(
                """{"route":"settings","parameters":{"tab":"privacy"}}""" + "\n",
                """{"link":"cdbsample://dialog"}""" + "\n",
            )
        assertEquals(expected, listOf(route.result.stdout, link.result.stdout))
    }

    @Test
    fun `exits one with the closest routes`() {
        val miss = AgentError.NotFound(listOf("settings"), MissingSubject.ROUTE)

        val run = harness.run(listOf("open", "setings")) { failed(miss) }

        val expected = "No route \"setings\" in SampleAppKt (pid 4812). Closest: \"settings\"\n"
        assertEquals(listOf<Any>(ExitCode.CHECK_FAILED.value, "", expected), resultOf(run))
    }

    @Test
    fun `says no route is registered for an unknown route in an app without routes`() {
        val miss = AgentError.NotFound(emptyList(), MissingSubject.ROUTE)

        val run = harness.run(listOf("open", "setings")) { failed(miss) }

        val expected = "No route \"setings\" in SampleAppKt (pid 4812): it registers no routes with cdb-hooks.\n"
        assertEquals(expected, run.result.stderr)
    }

    @Test
    fun `exits one when the app has no link handler`() {
        val miss = AgentError.NotFound(emptyList(), MissingSubject.LINK_HANDLER)

        val run = harness.run(listOf("open", "cdbsample://dialog")) { failed(miss) }

        val expected = "SampleAppKt (pid 4812) registers no link handler, so it cannot open cdbsample://dialog.\n"
        assertEquals(listOf<Any>(ExitCode.CHECK_FAILED.value, "", expected), resultOf(run))
    }

    @Test
    fun `exits one with the handler's exception`() {
        val threw = AgentError.HookFailed(FailedHook.Route("settings"), NO_ACCOUNT)

        val run = harness.run(listOf("open", "settings")) { failed(threw) }

        val expected = "The handler of route settings in SampleAppKt (pid 4812) threw $NO_ACCOUNT.\n"
        assertEquals(listOf<Any>(ExitCode.CHECK_FAILED.value, "", expected), resultOf(run))
    }

    @Test
    fun `exits one with the link handler's exception`() {
        val threw = AgentError.HookFailed(FailedHook.Link("cdbsample://x"), NO_ACCOUNT)

        val run = harness.run(listOf("open", "cdbsample://x")) { failed(threw) }

        val expected = "The link handler of SampleAppKt (pid 4812) threw $NO_ACCOUNT while opening cdbsample://x.\n"
        assertEquals(expected, run.result.stderr)
    }

    @Test
    fun `exits two for a bad parameter`() {
        val run = harness.run(listOf("open", "settings", "tab")) { answered(CommandResult.Opened) }

        assertEquals(ExitCode.BAD_USAGE.value, run.result.statusCode)
        assertTrue("tab is not a parameter." in run.result.stderr, "Stderr: ${run.result.stderr}")
        assertEquals(emptyList<Command>(), run.sent)
    }

    @Test
    fun `refuses an agent without the open command`() {
        harness.info = WINDOW_INFO

        val run = harness.run(listOf("open", "settings")) { answered(CommandResult.Opened) }

        assertEquals(ExitCode.NO_APP.value, run.result.statusCode)
        assertEquals(emptyList<Command>(), run.sent)
    }

    @Test
    fun `allows open as a script step`() {
        val result = StepCheck { cdbCommand(allAliveAppDirectory(home)) }.check(listOf("open", "settings"))

        assertEquals(StepCheckResult.Valid("open"), result)
    }

    private fun resultOf(run: CommandTestRun): List<Any> =
        listOf(run.result.statusCode, run.result.stdout, run.result.stderr)
}
