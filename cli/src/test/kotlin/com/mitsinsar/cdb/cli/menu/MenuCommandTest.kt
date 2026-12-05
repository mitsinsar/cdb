package com.mitsinsar.cdb.cli.menu

import com.mitsinsar.cdb.cli.ExitCode
import com.mitsinsar.cdb.cli.window.answered
import com.mitsinsar.cdb.cli.window.failed
import com.mitsinsar.cdb.protocol.request.Command
import com.mitsinsar.cdb.protocol.request.WindowSelector
import com.mitsinsar.cdb.protocol.response.AgentError
import com.mitsinsar.cdb.protocol.response.CommandResult
import com.mitsinsar.cdb.protocol.response.MissingSubject
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.io.TempDir
import java.nio.file.Path

class MenuCommandTest {
    @TempDir
    lateinit var home: Path

    private val harness by lazy { menuHarness(home) }
    private val listed = CommandResult.MenuList(MAIN_WINDOW, SAMPLE_MENUS)
    private val invoked = CommandResult.MenuInvoked(MAIN_WINDOW, listOf("View", "Work"), WORK_ITEM)

    @Test
    fun `lists the menu tree with shortcuts and states`() {
        val run = harness.run(listOf("menu")) { answered(listed) }

        val expected =
            "View\n" +
                "  Work       meta+3\n" +
                "  Export…            disabled\n" +
                "  Dark mode  meta+d  checked\n" +
                "Help\n" +
                "  About\n"
        assertEquals(listOf<Command>(Command.ListMenu(null)), run.sent)
        assertEquals(ExitCode.DONE.value, run.result.statusCode)
        assertEquals(expected, run.result.stdout)
    }

    @Test
    fun `chooses an item and says which`() {
        val run = harness.run(listOf("menu", "View", "Work", "-w", "Main")) { answered(invoked) }

        val expected = Command.InvokeMenu(WindowSelector.ByTitle("Main"), listOf("View", "Work"))
        assertEquals(listOf<Command>(expected), run.sent)
        assertEquals("Chose View > Work in SampleAppKt (pid 4812)\n", run.result.stdout)
    }

    @Test
    fun `exits 1 with the closest names for a missing item`() {
        val error = AgentError.NotFound(listOf("Work", "Export…"), MissingSubject.MENU)

        val run = harness.run(listOf("menu", "View", "Wrk")) { failed(error) }

        assertEquals(ExitCode.CHECK_FAILED.value, run.result.statusCode)
        assertEquals(
            "No menu entry \"View > Wrk\" in SampleAppKt (pid 4812). Closest: \"Work\", \"Export…\"\n",
            run.result.stderr,
        )
    }

    @Test
    fun `exits 1 when the app has no menu bar`() {
        val error = AgentError.NotFound(emptyList(), MissingSubject.MENU)

        val run = harness.run(listOf("menu")) { failed(error) }

        assertEquals(ExitCode.CHECK_FAILED.value, run.result.statusCode)
        assertEquals("No menu bar in SampleAppKt (pid 4812)\n", run.result.stderr)
    }

    @Test
    fun `says no menu bar when choosing an item in an app without one`() {
        val error = AgentError.NotFound(emptyList(), MissingSubject.MENU)

        val run = harness.run(listOf("menu", "View", "Work")) { failed(error) }

        assertEquals(ExitCode.CHECK_FAILED.value, run.result.statusCode)
        assertEquals("No menu bar in SampleAppKt (pid 4812)\n", run.result.stderr)
    }

    @Test
    fun `exits 2 with the agent's reason when a name follows an item`() {
        val message = "\"Work\" is an item, not a menu"

        val run = harness.run(listOf("menu", "View", "Work", "Now")) { failed(AgentError.BadRequest(message)) }

        assertEquals(ExitCode.BAD_USAGE.value, run.result.statusCode)
        assertTrue(run.result.stderr.contains(message), "Stderr: ${run.result.stderr}")
        assertFalse(run.result.stderr.contains("No menu bar"), "Stderr: ${run.result.stderr}")
    }

    @Test
    fun `exits 2 for a disabled item`() {
        val disabled = AgentError.BadRequest("\"Export…\" is disabled")

        val run = harness.run(listOf("menu", "View", "Export…")) { failed(disabled) }

        assertEquals(ExitCode.BAD_USAGE.value, run.result.statusCode)
        assertTrue(run.result.stderr.contains("\"Export…\" is disabled"), "Stderr: ${run.result.stderr}")
    }

    @Test
    fun `exits 2 for a path that ends on a menu`() {
        val message = "\"View\" is a menu; name one of its items: \"Work\", \"Settings\""

        val run = harness.run(listOf("menu", "View")) { failed(AgentError.BadRequest(message)) }

        assertEquals(ExitCode.BAD_USAGE.value, run.result.statusCode)
        assertTrue(run.result.stderr.contains(message), "Stderr: ${run.result.stderr}")
    }

    @Test
    fun `prints the json list`() {
        val run = harness.run(listOf("menu", "--json")) { answered(listed) }

        val json = run.result.stdout
        assertTrue(json.contains("\"menus\""), json)
        assertTrue(json.contains("\"shortcut\":\"meta+3\""), json)
        assertTrue(json.contains("\"window\""), json)
        assertTrue(json.contains("\"name\":\"SampleAppKt\""), json)
    }

    @Test
    fun `prints the json choice`() {
        val run = harness.run(listOf("menu", "View", "Work", "--json")) { answered(invoked) }

        val json = run.result.stdout
        assertTrue(json.contains("\"path\":[\"View\",\"Work\"]"), json)
        assertTrue(json.contains("\"item\":{"), json)
        assertTrue(json.contains("\"window\""), json)
    }

    @Test
    fun `refuses an agent too old for menus`() {
        harness.info = harness.info.copy(commands = emptyList())

        val run = harness.run(listOf("menu")) { answered(listed) }

        assertEquals(emptyList<Command>(), run.sent)
        assertTrue(run.result.stderr.contains("older"), "Stderr: ${run.result.stderr}")
    }
}
