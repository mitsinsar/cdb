package com.mitsinsar.cdb.cli.accessibility

import com.github.ajalt.clikt.core.subcommands
import com.github.ajalt.clikt.testing.test
import com.mitsinsar.cdb.cli.CLI_FLAG_NAMES
import com.mitsinsar.cdb.cli.CdbCommand
import com.mitsinsar.cdb.cli.CommandRunner
import com.mitsinsar.cdb.cli.RunnerSetup
import com.mitsinsar.cdb.cli.marks.MemoryMarkStore
import com.mitsinsar.cdb.cli.parseWithExitCodes
import com.mitsinsar.cdb.client.allAliveAppDirectory
import com.mitsinsar.cdb.client.connection.ClientResult
import com.mitsinsar.cdb.client.samplePortFile
import com.mitsinsar.cdb.client.writePortFile
import com.mitsinsar.cdb.protocol.json.toJsonText
import com.mitsinsar.cdb.protocol.request.Command
import com.mitsinsar.cdb.protocol.request.WindowSelector
import com.mitsinsar.cdb.protocol.response.CommandResult
import com.mitsinsar.cdb.protocol.response.Response
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.io.TempDir
import java.nio.file.Path

class AccessibilityCommandTest {
    @TempDir
    lateinit var home: Path

    private val notes = samplePortFile(pid = 101, name = "Notes")

    @Test
    fun `exits one when a control has no label`() {
        writePortFile(home, notes)
        val tree = auditedTree(auditedWindow(0, "Main", unlabelledButton))

        val result = run(listOf("accessibility")) { answered(tree) }

        assertEquals(1, result.statusCode)
        assertEquals(textOf(tree) + "\n", result.stdout)
    }

    @Test
    fun `exits zero when only unnamed elements are found`() {
        writePortFile(home, notes)
        val tree = auditedTree(auditedWindow(0, "Main", unnamedLogo))

        val result = run(listOf("accessibility")) { answered(tree) }

        assertEquals(0, result.statusCode)
        assertEquals(textOf(tree) + "\n", result.stdout)
    }

    @Test
    fun `prints json when asked`() {
        writePortFile(home, notes)
        val tree = auditedTree(auditedWindow(0, "Main", unnamedLogo))

        val result = run(listOf("accessibility", "--json")) { answered(tree) }

        val expected = AccessibilityPrinter.json(accessibilityReportOf(tree)).toJsonText()
        assertEquals(expected + "\n", result.stdout)
    }

    @Test
    fun `sends a numeric window as an index`() {
        writePortFile(home, notes)
        val sent = mutableListOf<Command>()

        run(listOf("accessibility", "-w", "1")) { command ->
            sent.add(command)
            answered(auditedTree(auditedWindow(1, "Dialog")))
        }

        assertEquals(listOf(Command.Dump(WindowSelector.ByIndex(1))), sent)
    }

    @Test
    fun `warns on stderr when the tree is partial`() {
        writePortFile(home, notes)
        val partial = auditedTree(auditedWindow(0, "Main", namedButton)).copy(isComplete = false)

        val result = run(listOf("accessibility")) { answered(partial) }

        assertEquals(AccessibilityText.PARTIAL_TREE + "\n", result.stderr)
    }

    @Test
    fun `notes on stderr and exits zero when no window is showing`() {
        writePortFile(home, notes)

        val result = run(listOf("accessibility")) { answered(auditedTree()) }

        assertEquals(0, result.statusCode)
        assertEquals("", result.stdout)
        assertEquals("No window of Notes (pid 101) is showing.\n", result.stderr)
    }

    @Test
    fun `exits three when no app is running`() {
        val result = run(listOf("accessibility")) { answered(auditedTree()) }

        assertEquals(3, result.statusCode)
    }

    private fun textOf(tree: CommandResult.TreeResult): String =
        AccessibilityPrinter.text(accessibilityReportOf(tree), "Notes (pid 101)")

    private fun run(
        arguments: List<String>,
        send: (Command) -> ClientResult,
    ) = CdbCommand()
        .subcommands(
            AccessibilityCommand(
                CommandRunner(
                    RunnerSetup(allAliveAppDirectory(home), CLI_FLAG_NAMES, MemoryMarkStore()),
                ) { _, command, _ -> send(command) },
            ),
        ).let { command ->
            command.test(arguments) { argv -> command.parseWithExitCodes(argv) }
        }

    private fun answered(result: CommandResult) = ClientResult.Answered(Response.Outcome.Success(result))
}
