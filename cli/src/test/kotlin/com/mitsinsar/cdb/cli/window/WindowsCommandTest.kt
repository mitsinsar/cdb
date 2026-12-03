package com.mitsinsar.cdb.cli.window

import com.mitsinsar.cdb.cli.ExitCode
import com.mitsinsar.cdb.protocol.request.Command
import com.mitsinsar.cdb.protocol.request.SLICE_ONE_COMMANDS
import com.mitsinsar.cdb.protocol.response.CommandResult
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.io.TempDir
import java.nio.file.Path

class WindowsCommandTest {
    @TempDir
    lateinit var home: Path

    private val harness by lazy { CommandTestHarness(home) { runner -> listOf(WindowsCommand(runner)) } }

    @Test
    fun `prints the windows`() {
        val run = harness.run(listOf("windows")) { answered(CommandResult.WindowList(listOf(MAIN_WINDOW))) }

        assertEquals(ExitCode.DONE.value, run.result.statusCode)
        assertEquals("0  frame  \"cdb sample\"  -20000,-20000 900x400  scale 2\n", run.result.stdout)
        assertEquals(listOf<Command>(Command.ListWindows), run.sent)
    }

    @Test
    fun `notes an app without a showing window and exits 0`() {
        val run = harness.run(listOf("windows")) { answered(CommandResult.WindowList(emptyList())) }

        assertEquals(ExitCode.DONE.value, run.result.statusCode)
        assertEquals("", run.result.stdout)
        assertEquals("SampleAppKt (pid 4812) has no showing window.\n", run.result.stderr)
    }

    @Test
    fun `prints json`() {
        val run = harness.run(listOf("windows", "--json")) { answered(CommandResult.WindowList(emptyList())) }

        assertEquals("{\"name\":\"SampleAppKt\",\"pid\":4812,\"windows\":[]}\n", run.result.stdout)
    }

    @Test
    fun `exits 3 when the agent is too old`() {
        harness.info = WINDOW_INFO.copy(commands = SLICE_ONE_COMMANDS)

        val run = harness.run(listOf("windows")) { answered(CommandResult.WindowList(emptyList())) }

        assertEquals(ExitCode.NO_APP.value, run.result.statusCode)
        assertEquals(
            "The agent in SampleAppKt (pid 4812) is older and doesn't support windows; relaunch it with cdb launch\n",
            run.result.stderr,
        )
        assertEquals(emptyList<Command>(), run.sent)
    }
}
