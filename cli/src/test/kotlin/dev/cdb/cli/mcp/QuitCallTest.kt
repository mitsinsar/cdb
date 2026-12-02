package dev.cdb.cli.mcp

import dev.cdb.cli.labelOf
import dev.cdb.cli.quit.QuitText
import dev.cdb.client.connection.ClientResult
import dev.cdb.client.samplePortFile
import dev.cdb.client.writePortFile
import dev.cdb.mcp.tools.cdb.QuitRequest
import dev.cdb.mcp.tools.cdb.ToolAnswer
import dev.cdb.protocol.request.COMMAND_QUIT
import dev.cdb.protocol.request.Command
import dev.cdb.protocol.request.SLICE_ONE_COMMANDS
import dev.cdb.protocol.response.CommandResult
import dev.cdb.protocol.response.Response
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.io.TempDir
import java.nio.file.Path

private const val TIMEOUT_MS = 1_000L

class QuitCallTest {
    @TempDir
    lateinit var home: Path

    private val app = samplePortFile(pid = 4812L, name = "SampleAppKt")

    @Test
    fun `answers the quit`() {
        val answer = quit(hasExited = true) as ToolAnswer.Succeeded

        assertEquals(QuitText.quit(labelOf(app)), answer.text)
    }

    @Test
    fun `fails when the app is still running`() {
        val answer = quit(hasExited = false)

        val message = QuitText.stillRunning(labelOf(app), app.pid, "1s")
        assertEquals(ToolAnswer.Failed(message), answer)
    }

    private fun quit(hasExited: Boolean): ToolAnswer {
        writePortFile(home, app)
        val tools = cliToolsAnswering(home, hasExited) { command -> answer(command) }
        return tools.quit(QuitRequest(timeoutMs = TIMEOUT_MS))
    }

    private fun answer(command: Command): ClientResult =
        when (command) {
            Command.Info -> answered(CommandResult.InfoResult("0.1.0", 1, SLICE_ONE_COMMANDS + COMMAND_QUIT))
            Command.Quit -> answered(CommandResult.QuitRequested(closedWindows = 1))
            else -> error("Unexpected command $command")
        }

    private fun answered(result: CommandResult): ClientResult = ClientResult.Answered(Response.Outcome.Success(result))
}
