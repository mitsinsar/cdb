package com.mitsinsar.cdb.cli.dump

import com.github.ajalt.clikt.core.subcommands
import com.github.ajalt.clikt.testing.test
import com.mitsinsar.cdb.cli.AgentErrorText
import com.mitsinsar.cdb.cli.CLI_FLAG_NAMES
import com.mitsinsar.cdb.cli.CdbCommand
import com.mitsinsar.cdb.cli.CliText
import com.mitsinsar.cdb.cli.CommandRunner
import com.mitsinsar.cdb.cli.RunnerSetup
import com.mitsinsar.cdb.cli.dialog.CLI_FILE_DIALOG_NAMES
import com.mitsinsar.cdb.cli.marks.MemoryMarkStore
import com.mitsinsar.cdb.cli.parseWithExitCodes
import com.mitsinsar.cdb.client.allAliveAppDirectory
import com.mitsinsar.cdb.client.connection.ClientResult
import com.mitsinsar.cdb.client.samplePortFile
import com.mitsinsar.cdb.client.writePortFile
import com.mitsinsar.cdb.protocol.request.Command
import com.mitsinsar.cdb.protocol.request.WindowSelector
import com.mitsinsar.cdb.protocol.response.AgentError
import com.mitsinsar.cdb.protocol.response.CommandResult
import com.mitsinsar.cdb.protocol.response.CommandResultCodec
import com.mitsinsar.cdb.protocol.response.MissingSubject
import com.mitsinsar.cdb.protocol.response.Response
import com.mitsinsar.cdb.protocol.tree.WindowTree
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.io.TempDir
import java.nio.file.Path

class DumpCommandTest {
    @TempDir
    lateinit var home: Path

    private val notes = samplePortFile(pid = 101, name = "Notes")
    private val tree = sampleTree(sampleNode())

    @Test
    fun `prints the tree as text and exits zero`() {
        writePortFile(home, notes)

        val result = run(listOf("dump")) { answered(tree) }

        assertEquals(0, result.statusCode)
        assertEquals(printTree(tree) + "\n", result.stdout)
        assertEquals("", result.stderr)
    }

    @Test
    fun `prints the tree in the protocol shape when json is asked`() {
        writePortFile(home, notes)

        val result = run(listOf("dump", "--json")) { answered(tree) }

        assertEquals(CommandResultCodec.encode(tree) + "\n", result.stdout)
    }

    @Test
    fun `sends a numeric window as an index`() {
        writePortFile(home, notes)
        val sent = mutableListOf<Command>()

        run(listOf("dump", "-w", "1")) { command -> answered(tree).also { sent.add(command) } }

        assertEquals(listOf(Command.Dump(WindowSelector.ByIndex(1))), sent)
    }

    @Test
    fun `warns on stderr when test tags are not available`() {
        writePortFile(home, notes)

        val result = run(listOf("dump")) { answered(sampleTree(sampleNode(), hasTestTags = false)) }

        assertEquals(CliText.TEST_TAGS_UNAVAILABLE + "\n", result.stderr)
    }

    @Test
    fun `warns on stderr and exits zero when the tree is partial`() {
        writePortFile(home, notes)
        val partial = tree.copy(isComplete = false)

        val result = run(listOf("dump")) { answered(partial) }

        assertEquals(0, result.statusCode)
        assertEquals(printTree(partial) + "\n", result.stdout)
        assertEquals(CliText.PARTIAL_TREE + "\n", result.stderr)
    }

    @Test
    fun `warns on stderr when the tree printed as json is partial`() {
        writePortFile(home, notes)
        val partial = tree.copy(isComplete = false)

        val result = run(listOf("dump", "--json")) { answered(partial) }

        assertEquals(CommandResultCodec.encode(partial) + "\n", result.stdout)
        assertEquals(CliText.PARTIAL_TREE + "\n", result.stderr)
    }

    @Test
    fun `does not warn about test tags when no window is showing`() {
        writePortFile(home, notes)
        val empty = CommandResult.TreeResult(emptyList(), hasTestTags = false)

        val result = run(listOf("dump")) { answered(empty) }

        assertEquals("", result.stdout)
        assertFalse(result.stderr.contains(CliText.TEST_TAGS_UNAVAILABLE))
    }

    @Test
    fun `says on stderr that no window is showing when the dump is empty`() {
        writePortFile(home, notes)
        val empty = CommandResult.TreeResult(emptyList(), hasTestTags = true)

        val result = run(listOf("dump")) { answered(empty) }

        assertEquals(0, result.statusCode)
        assertEquals("", result.stdout)
        assertEquals("No window of Notes (pid 101) is showing.\n", result.stderr)
    }

    @Test
    fun `prints the empty result as json when no window is showing`() {
        writePortFile(home, notes)
        val empty = CommandResult.TreeResult(emptyList(), hasTestTags = true)

        val result = run(listOf("dump", "--json")) { answered(empty) }

        assertEquals(CommandResultCodec.encode(empty) + "\n", result.stdout)
        assertEquals("", result.stderr)
    }

    @Test
    fun `hints on stderr at the dialog commands for a file dialog and leaves stdout alone`() {
        writePortFile(home, notes)
        val dialogTree =
            CommandResult.TreeResult(
                listOf(WindowTree(0, "Open", sampleNode(), isFileDialog = true)),
                true,
            )

        val result = run(listOf("dump")) { answered(dialogTree) }

        val hint = CLI_FILE_DIALOG_NAMES.hint("Open")
        assertEquals(printTree(dialogTree) + "\n", result.stdout)
        assertEquals(hint + "\n", result.stderr)
    }

    @Test
    fun `says nothing about file dialogs when none is showing`() {
        writePortFile(home, notes)

        val result = run(listOf("dump")) { answered(tree) }

        assertEquals("", result.stderr)
    }

    @Test
    fun `names the missing window and the closest titles when no window matches`() {
        writePortFile(home, notes)
        val windowMiss = AgentError.NotFound(closest = listOf("Settings"), subject = MissingSubject.WINDOW)
        val notFound = Response.Outcome.Failure(windowMiss)

        val result = run(listOf("dump", "-w", "Setings")) { ClientResult.Answered(notFound) }

        assertEquals(1, result.statusCode)
        assertEquals("No window \"Setings\" in Notes (pid 101). Closest: \"Settings\"\n", result.stderr)
    }

    @Test
    fun `exits four when the agent answers with another kind of result`() {
        writePortFile(home, notes)

        val result = run(listOf("dump")) { answered(CommandResult.InfoResult("0.1.0", windowCount = 1)) }

        assertEquals(4, result.statusCode)
        assertEquals("", result.stdout)
        assertEquals(AgentErrorText.unexpectedResult("Notes (pid 101)") + "\n", result.stderr)
    }

    @Test
    fun `prints the compact tree when compact is asked`() {
        writePortFile(home, notes)

        val result = run(listOf("dump", "--compact", "--max-depth", "1")) { answered(tree) }

        assertEquals(printCompactTree(tree, CompactOptions(maxDepth = 1)) + "\n", result.stdout)
    }

    @Test
    fun `prints the filtered tree as json when filter and json are asked`() {
        writePortFile(home, notes)

        val result = run(listOf("dump", "--json", "--filter", "nothing here")) { answered(tree) }

        assertEquals(CommandResultCodec.encode(filterTree(tree, "nothing here")) + "\n", result.stdout)
    }

    @Test
    fun `says on stderr that nothing matches the filter`() {
        writePortFile(home, notes)

        val result = run(listOf("dump", "--compact", "--filter", "nothing here")) { answered(tree) }

        assertEquals(0, result.statusCode)
        assertEquals(CliText.noNodeMatches("nothing here") + "\n", result.stderr)
    }

    @Test
    fun `exits two when filter is given without compact or json`() {
        writePortFile(home, notes)

        val result = run(listOf("dump", "--filter", "Save")) { answered(tree) }

        assertEquals(2, result.statusCode)
        assertTrue(result.stderr.contains(CliText.FILTER_NEEDS_COMPACT_OR_JSON))
    }

    @Test
    fun `exits two when max depth is given without compact`() {
        writePortFile(home, notes)

        val result = run(listOf("dump", "--max-depth", "2")) { answered(tree) }

        assertEquals(2, result.statusCode)
        assertTrue(result.stderr.contains(CliText.MAX_DEPTH_NEEDS_COMPACT))
    }

    @Test
    fun `points to filter when max depth is given with json`() {
        writePortFile(home, notes)

        val result = run(listOf("dump", "--json", "--max-depth", "2")) { answered(tree) }

        assertEquals(2, result.statusCode)
        assertTrue(result.stderr.contains(CliText.MAX_DEPTH_WITH_JSON), "Stderr: ${result.stderr}")
    }

    @Test
    fun `exits two when compact is combined with json`() {
        writePortFile(home, notes)

        val result = run(listOf("dump", "--compact", "--json")) { answered(tree) }

        assertEquals(2, result.statusCode)
        assertTrue(result.stderr.contains(CliText.COMPACT_WITH_JSON))
    }

    private fun run(
        arguments: List<String>,
        send: (Command) -> ClientResult,
    ) = CdbCommand()
        .subcommands(
            DumpCommand(
                CommandRunner(
                    RunnerSetup(allAliveAppDirectory(home), CLI_FLAG_NAMES, MemoryMarkStore()),
                ) { _, command, _ -> send(command) },
            ),
        ).let { command ->
            command.test(arguments) { argv -> command.parseWithExitCodes(argv) }
        }

    private fun answered(result: CommandResult) = ClientResult.Answered(Response.Outcome.Success(result))
}
