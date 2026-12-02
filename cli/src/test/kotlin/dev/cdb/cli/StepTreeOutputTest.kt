package dev.cdb.cli

import com.github.ajalt.clikt.testing.test
import dev.cdb.client.allAliveAppDirectory
import dev.cdb.client.samplePortFile
import dev.cdb.client.writePortFile
import dev.cdb.protocol.request.COMMAND_CLIPBOARD_GET
import dev.cdb.protocol.request.Command
import dev.cdb.protocol.request.SLICE_ONE_COMMANDS
import dev.cdb.protocol.response.CommandResult
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.io.TempDir
import java.nio.file.Path

private const val CLIPBOARD_TEXT = "Hello"

class StepTreeOutputTest {
    @TempDir
    lateinit var home: Path

    @TempDir
    lateinit var folder: Path

    private val agent = FakeAgent(::answerTo)

    @AfterEach
    fun stopAgent() {
        agent.close()
    }

    @Test
    fun `ends a clipboard step's line before run's summary when stdout is piped`() {
        writePortFile(home, samplePortFile(pid = 101, name = "Notes").copy(port = agent.port))
        val script = folder.resolve("copy.cdb")
        script.toFile().writeText("clipboard get\n", Charsets.UTF_8)

        val tree = cdbCommand(allAliveAppDirectory(home))
        val result = tree.test(listOf("run", script.toString())) { argv -> tree.parseWithExitCodes(argv) }

        assertEquals(ExitCode.DONE.value, result.statusCode, result.stderr)
        val lines = result.stdout.lines()
        assertEquals(CLIPBOARD_TEXT, lines.first())
        assertTrue(lines[1].startsWith("Ran 1 step from $script in "), result.stdout)
    }

    private fun answerTo(command: Command): CommandResult =
        when (command) {
            is Command.ClipboardGet -> CommandResult.ClipboardText(CLIPBOARD_TEXT)
            else -> CommandResult.InfoResult("0.4.0", windowCount = 1, SLICE_ONE_COMMANDS + COMMAND_CLIPBOARD_GET)
        }
}
