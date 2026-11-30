package dev.cdb.cli.mcp

import dev.cdb.cli.SELECTOR_FEATURES
import dev.cdb.cli.client.ClientResult
import dev.cdb.cli.samplePortFile
import dev.cdb.cli.writePortFile
import dev.cdb.mcp.tools.cdb.KeyRequest
import dev.cdb.mcp.tools.cdb.RequestedKey
import dev.cdb.mcp.tools.cdb.ToolAnswer
import dev.cdb.mcp.tools.cdb.TypeRequest
import dev.cdb.mcp.tools.cdb.WaitRequest
import dev.cdb.protocol.request.COMMAND_KEY
import dev.cdb.protocol.request.COMMAND_TYPE
import dev.cdb.protocol.request.COMMAND_WAIT
import dev.cdb.protocol.request.Command
import dev.cdb.protocol.request.KeyName
import dev.cdb.protocol.request.KeyPress
import dev.cdb.protocol.request.SLICE_ONE_COMMANDS
import dev.cdb.protocol.request.TapTarget
import dev.cdb.protocol.request.TextMatch
import dev.cdb.protocol.request.WaitCondition
import dev.cdb.protocol.response.CommandResult
import dev.cdb.protocol.response.Response
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.io.TempDir
import java.nio.file.Path

private val INPUT_COMMANDS = SLICE_ONE_COMMANDS + listOf(COMMAND_TYPE, COMMAND_KEY, COMMAND_WAIT)

class InputCallsTest {
    @TempDir
    lateinit var home: Path

    private val sent = mutableListOf<Command>()

    @Test
    fun `sends the role and regex of the element to type into`() {
        val request = TypeRequest(text = "hi", into = "^Search", role = "text", regex = true)

        tools().type(request)

        val target = TapTarget.ByText("^Search", TextMatch.REGEX, index = null, role = "text")
        assertEquals(listOf<Command>(Command.Type("hi", target, window = null, clear = false)), sent)
    }

    @Test
    fun `sends a role alone as the element to press on`() {
        val request = KeyRequest(keys = listOf(RequestedKey("tab", KeyPress(KeyName.TAB))), role = "text")

        tools().key(request)

        val expected = Command.Key(listOf(KeyPress(KeyName.TAB)), TapTarget.ByRole("text", index = null), window = null)
        assertEquals(listOf<Command>(expected), sent)
    }

    @Test
    fun `sends the role and regex of the element to wait for`() {
        tools().wait(WaitRequest(text = "^Saved", role = "label", regex = true))

        val target = TapTarget.ByText("^Saved", TextMatch.REGEX, index = null, role = "label")
        assertEquals(listOf(WaitCondition.Appears(target)), sent.map { command -> (command as Command.Wait).condition })
    }

    @Test
    fun `refuses regex without the text of the element to type into`() {
        val answer = tools().type(TypeRequest(text = "hi", intoTag = "search", regex = true))

        val expected = "\"regex\" reads the text of \"into\" as a pattern, so it needs \"into\"."
        assertEquals(ToolAnswer.InvalidArguments(expected), answer)
    }

    @Test
    fun `refuses regex without the text of the element to wait for`() {
        val answer = tools().wait(WaitRequest(tag = "saved", regex = true))

        val expected = "\"regex\" reads the text of \"text\" as a pattern, so it needs \"text\"."
        assertEquals(ToolAnswer.InvalidArguments(expected), answer)
    }

    private fun tools(): CliCdbTools {
        writePortFile(home, samplePortFile(pid = 101, name = "Notes"))
        val info = CommandResult.InfoResult("0.4.0", windowCount = 1, INPUT_COMMANDS, features = SELECTOR_FEATURES)
        return cliToolsAnswering(home) { command ->
            if (command == Command.Info) return@cliToolsAnswering ClientResult.Answered(Response.Outcome.Success(info))
            sent.add(command)
            ClientResult.Refused("not answered in these tests")
        }
    }
}
