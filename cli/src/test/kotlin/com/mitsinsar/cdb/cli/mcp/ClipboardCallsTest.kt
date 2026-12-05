package com.mitsinsar.cdb.cli.mcp

import com.mitsinsar.cdb.cli.SELECTOR_FEATURES
import com.mitsinsar.cdb.cli.dump.sampleNode
import com.mitsinsar.cdb.client.connection.ClientResult
import com.mitsinsar.cdb.client.samplePortFile
import com.mitsinsar.cdb.client.writePortFile
import com.mitsinsar.cdb.mcp.tools.cdb.ClipboardGetRequest
import com.mitsinsar.cdb.mcp.tools.cdb.ClipboardSetRequest
import com.mitsinsar.cdb.mcp.tools.cdb.PasteRequest
import com.mitsinsar.cdb.mcp.tools.cdb.ToolAnswer
import com.mitsinsar.cdb.protocol.request.COMMAND_CLIPBOARD_GET
import com.mitsinsar.cdb.protocol.request.COMMAND_CLIPBOARD_SET
import com.mitsinsar.cdb.protocol.request.COMMAND_PASTE
import com.mitsinsar.cdb.protocol.request.Command
import com.mitsinsar.cdb.protocol.request.DEFAULT_TARGET_WAIT_MS
import com.mitsinsar.cdb.protocol.request.SLICE_ONE_COMMANDS
import com.mitsinsar.cdb.protocol.request.TapTarget
import com.mitsinsar.cdb.protocol.request.TextMatch
import com.mitsinsar.cdb.protocol.response.AgentError
import com.mitsinsar.cdb.protocol.response.CommandResult
import com.mitsinsar.cdb.protocol.response.CommandResultCodec
import com.mitsinsar.cdb.protocol.response.Response
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.io.TempDir
import java.nio.file.Path

private const val SECRET = "zebra-secret-42"
private val CLIPBOARD_COMMANDS =
    SLICE_ONE_COMMANDS + listOf(COMMAND_CLIPBOARD_GET, COMMAND_CLIPBOARD_SET, COMMAND_PASTE)

class ClipboardCallsTest {
    @TempDir
    lateinit var home: Path

    private val sent = mutableListOf<Command>()
    private val search = sampleNode(name = "Search").copy(role = "text")

    @Test
    fun `answers the clipboard text as the text of the answer`() {
        val result = CommandResult.ClipboardText("hi")

        val answer = tools(result).clipboardGet(ClipboardGetRequest())

        assertEquals(ToolAnswer.Succeeded("hi", CommandResultCodec.encodeObject(result)), answer)
        assertEquals(listOf<Command>(Command.ClipboardGet), sent)
    }

    @Test
    fun `answers an empty text when the clipboard holds no text`() {
        val answer = tools(CommandResult.ClipboardText(null)).clipboardGet(ClipboardGetRequest())

        assertEquals("", (answer as ToolAnswer.Succeeded).text)
    }

    @Test
    fun `sends the text to put on the clipboard and answers the character count`() {
        val answer = tools(CommandResult.ClipboardWritten).clipboardSet(ClipboardSetRequest(text = SECRET))

        assertEquals(listOf<Command>(Command.ClipboardSet(SECRET)), sent)
        assertEquals("Set the clipboard (15 characters)", (answer as ToolAnswer.Succeeded).text)
        assertFalse(answer.toString().contains(SECRET), "Answer: $answer")
    }

    @Test
    fun `sends the role and regex of the element to paste into`() {
        val request = PasteRequest(text = "hi", into = "^Search", role = "text", regex = true)

        tools(CommandResult.Pasted(search, 2)).paste(request)

        val target = TapTarget.ByText("^Search", TextMatch.REGEX, index = null, role = "text")
        assertEquals(
            listOf<Command>(
                Command.Paste("hi", target, window = null, restore = true, targetWaitMs = DEFAULT_TARGET_WAIT_MS),
            ),
            sent,
        )
    }

    @Test
    fun `sends no restore when asked`() {
        tools(CommandResult.Pasted(null, 2)).paste(PasteRequest(text = "hi", noRestore = true))

        assertEquals(listOf<Command>(Command.Paste("hi", target = null, window = null, restore = false)), sent)
    }

    @Test
    fun `answers what was pasted and where without the text`() {
        val answer =
            tools(
                CommandResult.Pasted(search, SECRET.length),
            ).paste(PasteRequest(text = SECRET, into = "Search"))

        assertEquals("Pasted 15 characters into text \"Search\"", (answer as ToolAnswer.Succeeded).text)
        assertFalse(answer.toString().contains(SECRET), "Answer: $answer")
    }

    @Test
    fun `keeps the pasted text out of a refusal`() {
        val answer = tools(AgentError.BadRequest("No element has keyboard focus")).paste(PasteRequest(text = SECRET))

        assertTrue(answer is ToolAnswer.Failed, "Answer: $answer")
        assertFalse(answer.toString().contains(SECRET), "Answer: $answer")
    }

    @Test
    fun `keeps the pasted text out of a refusal to combine the arguments`() {
        val request = PasteRequest(text = SECRET, into = "Search", intoTag = "search")

        val answer = tools(CommandResult.Pasted(search, 1)).paste(request)

        assertTrue(answer is ToolAnswer.InvalidArguments, "Answer: $answer")
        assertFalse(answer.toString().contains(SECRET), "Answer: $answer")
        assertEquals(emptyList<Command>(), sent)
    }

    @Test
    fun `keeps the text to set out of a refusal`() {
        val answer =
            tools(
                AgentError.Internal("The clipboard is busy"),
            ).clipboardSet(ClipboardSetRequest(text = SECRET))

        assertTrue(answer is ToolAnswer.Failed, "Answer: $answer")
        assertFalse(answer.toString().contains(SECRET), "Answer: $answer")
    }

    private fun tools(result: CommandResult): CliCdbTools = tools(Response.Outcome.Success(result))

    private fun tools(error: AgentError): CliCdbTools = tools(Response.Outcome.Failure(error))

    private fun tools(outcome: Response.Outcome): CliCdbTools {
        writePortFile(home, samplePortFile(pid = 101, name = "Notes"))
        val info =
            CommandResult.InfoResult("0.4.0", windowCount = 1, CLIPBOARD_COMMANDS, features = SELECTOR_FEATURES)
        return cliToolsAnswering(home) { command ->
            if (command == Command.Info) return@cliToolsAnswering answered(Response.Outcome.Success(info))
            sent.add(command)
            answered(outcome)
        }
    }

    private fun answered(outcome: Response.Outcome) = ClientResult.Answered(outcome)

    @Test
    fun `sends noScroll with a paste`() {
        tools(CommandResult.Pasted(search, 2)).paste(PasteRequest(text = "hi", into = "Search", noScroll = true))

        assertEquals(listOf(false), sent.map { command -> (command as Command.Paste).scrollIntoView })
    }
}
