package com.mitsinsar.cdb.cli.dialog

import com.mitsinsar.cdb.cli.ExitCode
import com.mitsinsar.cdb.cli.window.answered
import com.mitsinsar.cdb.cli.window.failed
import com.mitsinsar.cdb.protocol.request.Command
import com.mitsinsar.cdb.protocol.request.SLICE_ONE_COMMANDS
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

class DialogChooseCommandTest {
    @TempDir
    lateinit var home: Path

    private var osName = MAC_OS_NAME
    private val workingDirectory = Path.of("/work/project")
    private val harness by lazy { dialogHarness(home, DialogEnvironment(workingDirectory, osName)) }

    @Test
    fun `sends absolute paths resolved against the working directory`() {
        val run = harness.run(listOf("dialog", "choose", "notes/a b.txt", "../x/ü.txt", "/abs/c.txt")) { chosen() }

        val absolutePaths =
            listOf(
                "/work/project/notes/a b.txt",
                "/work/x/ü.txt",
                "/abs/c.txt",
            ).map { path -> Path.of(path).toString() }
        val expected = Command.DialogChoose(null, absolutePaths)
        assertEquals(listOf<Command>(expected), run.sent)
    }

    @Test
    fun `sends the window that was asked for`() {
        val run = harness.run(listOf("dialog", "choose", "-w", "Open", "a.txt")) { chosen() }

        assertEquals(WindowSelector.ByTitle("Open"), (run.sent.single() as Command.DialogChoose).window)
    }

    @Test
    fun `prints what it chose`() {
        val run = harness.run(listOf("dialog", "choose", "/a.txt")) { chosen("/a.txt") }

        assertEquals(ExitCode.DONE.value, run.result.statusCode)
        assertEquals("Chose /a.txt in \"Open\"\n", run.result.stdout)
    }

    @Test
    fun `prints several chosen paths joined by commas`() {
        val run = harness.run(listOf("dialog", "choose", "/a.txt", "/b.txt")) { chosen("/a.txt", "/b.txt") }

        assertEquals("Chose /a.txt, /b.txt in \"Open\"\n", run.result.stdout)
    }

    @Test
    fun `prints the macOS panel note on stderr on macOS`() {
        val run = harness.run(listOf("dialog", "choose", "/a.txt")) { chosen("/a.txt") }

        assertEquals("$MAC_PANEL_NOTE\n", run.result.stderr)
    }

    @Test
    fun `prints the system dialog note on other systems`() {
        osName = LINUX_OS_NAME

        val run = harness.run(listOf("dialog", "choose", "/a.txt")) { chosen("/a.txt") }

        assertEquals("$OTHER_PANEL_NOTE\n", run.result.stderr)
    }

    @Test
    fun `warns when the dialog's files could not be set`() {
        val run = harness.run(listOf("dialog", "choose", "/a.txt")) { chosen("/a.txt", areFilesSet = false) }

        assertEquals(ExitCode.DONE.value, run.result.statusCode)
        assertTrue(run.result.stderr.contains(FILES_NOT_SET_NOTE), "Stderr: ${run.result.stderr}")
    }

    @Test
    fun `does not warn when the dialog's files were set`() {
        val run = harness.run(listOf("dialog", "choose", "/a.txt")) { chosen("/a.txt") }

        assertFalse(run.result.stderr.contains(FILES_NOT_SET_NOTE), "Stderr: ${run.result.stderr}")
    }

    @Test
    fun `exits 1 with the showing windows when no file dialog is open`() {
        val missing = AgentError.NotFound(listOf("Main"), MissingSubject.FILE_DIALOG)

        val run = harness.run(listOf("dialog", "choose", "/a.txt")) { failed(missing) }

        assertEquals(ExitCode.CHECK_FAILED.value, run.result.statusCode)
        assertEquals("No file dialog open in SampleAppKt (pid 4812). Showing: \"Main\"\n", run.result.stderr)
    }

    @Test
    fun `exits 2 with the agent's message for a refused path`() {
        val refused = AgentError.BadRequest("No file at /a.txt")

        val run = harness.run(listOf("dialog", "choose", "/a.txt")) { failed(refused) }

        assertEquals(ExitCode.BAD_USAGE.value, run.result.statusCode)
        assertTrue(run.result.stderr.contains("No file at /a.txt"), "Stderr: ${run.result.stderr}")
    }

    @Test
    fun `exits 3 naming the agent as too old when it does not know the command`() {
        harness.info = CommandResult.InfoResult("0.3.0", windowCount = 1, SLICE_ONE_COMMANDS)

        val run = harness.run(listOf("dialog", "choose", "/a.txt")) { chosen("/a.txt") }

        assertEquals(ExitCode.NO_APP.value, run.result.statusCode)
        assertTrue(run.result.stderr.contains("doesn't support dialogChoose"), "Stderr: ${run.result.stderr}")
        assertEquals(emptyList<Command>(), run.sent)
    }

    @Test
    fun `exits 2 when no path is given`() {
        val run = harness.run(listOf("dialog", "choose")) { chosen() }

        assertEquals(ExitCode.BAD_USAGE.value, run.result.statusCode)
        assertEquals(emptyList<Command>(), run.sent)
    }

    @Test
    fun `prints the json result`() {
        val run = harness.run(listOf("dialog", "choose", "/a.txt", "--json")) { chosen("/a.txt") }

        val json = run.result.stdout
        assertTrue(json.contains("\"action\":\"chose\""), json)
        assertTrue(json.contains("\"paths\":[\"/a.txt\"]"), json)
        assertTrue(json.contains("\"filesSet\":true"), json)
        assertTrue(json.contains("\"title\":\"Open\""), json)
        assertTrue(json.contains("\"mode\":\"open\""), json)
        assertTrue(json.contains("\"pid\":4812"), json)
    }

    private fun chosen(
        vararg paths: String,
        areFilesSet: Boolean = true,
    ) = answered(CommandResult.FileDialogChosen(OPEN_DIALOG, paths.toList(), areFilesSet))
}
