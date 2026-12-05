package com.mitsinsar.cdb.cli.mcp

import com.mitsinsar.cdb.cli.SELECTOR_FEATURES
import com.mitsinsar.cdb.cli.dump.sampleNode
import com.mitsinsar.cdb.cli.marks.MemoryMarkStore
import com.mitsinsar.cdb.cli.marks.sampleMarkSet
import com.mitsinsar.cdb.client.connection.ClientResult
import com.mitsinsar.cdb.client.samplePortFile
import com.mitsinsar.cdb.client.writePortFile
import com.mitsinsar.cdb.mcp.tools.cdb.KeyRequest
import com.mitsinsar.cdb.mcp.tools.cdb.RequestedKey
import com.mitsinsar.cdb.mcp.tools.cdb.ToolAnswer
import com.mitsinsar.cdb.mcp.tools.cdb.TypeRequest
import com.mitsinsar.cdb.mcp.tools.cdb.WaitRequest
import com.mitsinsar.cdb.protocol.request.COMMAND_KEY
import com.mitsinsar.cdb.protocol.request.COMMAND_TYPE
import com.mitsinsar.cdb.protocol.request.COMMAND_WAIT
import com.mitsinsar.cdb.protocol.request.Command
import com.mitsinsar.cdb.protocol.request.DEFAULT_TARGET_WAIT_MS
import com.mitsinsar.cdb.protocol.request.FEATURE_CLEAR_FIELD
import com.mitsinsar.cdb.protocol.request.FEATURE_SELECTOR_MARK
import com.mitsinsar.cdb.protocol.request.KeyName
import com.mitsinsar.cdb.protocol.request.KeyPress
import com.mitsinsar.cdb.protocol.request.SLICE_ONE_COMMANDS
import com.mitsinsar.cdb.protocol.request.TapTarget
import com.mitsinsar.cdb.protocol.request.TextMatch
import com.mitsinsar.cdb.protocol.request.WaitCondition
import com.mitsinsar.cdb.protocol.response.CommandResult
import com.mitsinsar.cdb.protocol.response.Response
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.io.TempDir
import java.nio.file.Path

private val INPUT_COMMANDS = SLICE_ONE_COMMANDS + listOf(COMMAND_TYPE, COMMAND_KEY, COMMAND_WAIT)

class InputCallsTest {
    @TempDir
    lateinit var home: Path

    private val sent = mutableListOf<Command>()
    private val marks = MemoryMarkStore()
    private val notes = samplePortFile(pid = 101, name = "Notes")

    @Test
    fun `sends the role and regex of the element to type into`() {
        val request = TypeRequest(text = "hi", into = "^Search", role = "text", regex = true)

        tools().type(request)

        val target = TapTarget.ByText("^Search", TextMatch.REGEX, index = null, role = "text")
        assertEquals(
            listOf<Command>(
                Command.Type("hi", target, window = null, clear = false, targetWaitMs = DEFAULT_TARGET_WAIT_MS),
            ),
            sent,
        )
    }

    @Test
    fun `sends a role alone as the element to press on`() {
        val request = KeyRequest(keys = listOf(RequestedKey("tab", KeyPress(KeyName.TAB))), role = "text")

        tools().key(request)

        val expected =
            Command.Key(
                listOf(KeyPress(KeyName.TAB)),
                TapTarget.ByRole("text", index = null),
                window = null,
                targetWaitMs = DEFAULT_TARGET_WAIT_MS,
            )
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

    @Test
    fun `types into a numbered element`() {
        marks.save(notes, sampleMarkSet())

        tools().type(TypeRequest(text = "hi", intoMark = 2))

        val target = TapTarget.ByMark(2, sampleMarkSet().marks[1].element)
        assertEquals(
            listOf<Command>(
                Command.Type("hi", target, window = null, clear = false, targetWaitMs = DEFAULT_TARGET_WAIT_MS),
            ),
            sent,
        )
    }

    @Test
    fun `presses on a numbered element`() {
        marks.save(notes, sampleMarkSet())

        tools().key(KeyRequest(keys = listOf(RequestedKey("tab", KeyPress(KeyName.TAB))), onMark = 1))

        val target = TapTarget.ByMark(1, sampleMarkSet().marks[0].element)
        assertEquals(
            listOf<Command>(
                Command.Key(
                    listOf(KeyPress(KeyName.TAB)),
                    target,
                    window = null,
                    targetWaitMs = DEFAULT_TARGET_WAIT_MS,
                ),
            ),
            sent,
        )
    }

    @Test
    fun `refuses an into mark with an into tag`() {
        val answer = tools().type(TypeRequest(text = "hi", intoTag = "search", intoMark = 2))

        val expected = "Give at most one of \"into\", \"intoTag\" and \"intoMark\"."
        assertEquals(ToolAnswer.InvalidArguments(expected), answer)
    }

    @Test
    fun `answers a cleared field without typing`() {
        val search = sampleNode(name = "Search").copy(role = "text")

        val answer =
            tools(answered(CommandResult.Typed(search, characterCount = 0)))
                .type(TypeRequest(text = "", into = "Search", clear = true))

        assertEquals("Cleared text \"Search\"", (answer as ToolAnswer.Succeeded).text)
        val target = TapTarget.ByText("Search", TextMatch.EXACT, index = null, role = null)
        assertEquals(
            listOf<Command>(
                Command.Type("", target, window = null, clear = true, targetWaitMs = DEFAULT_TARGET_WAIT_MS),
            ),
            sent,
        )
    }

    private fun answered(result: CommandResult): ClientResult = ClientResult.Answered(Response.Outcome.Success(result))

    private fun tools(answer: ClientResult = ClientResult.Refused("not answered in these tests")): CliCdbTools {
        writePortFile(home, notes)
        val features = SELECTOR_FEATURES + FEATURE_SELECTOR_MARK + FEATURE_CLEAR_FIELD
        val info = CommandResult.InfoResult("0.4.0", windowCount = 1, INPUT_COMMANDS, features = features)
        val infoAnswer = ClientResult.Answered(Response.Outcome.Success(info))
        return cliToolsRemembering(home, marks) { command ->
            if (command == Command.Info) return@cliToolsRemembering infoAnswer
            sent.add(command)
            answer
        }
    }

    @Test
    fun `sends the requested wait with a type`() {
        tools().type(TypeRequest(text = "hi", into = "Search", waitMs = 7_000))

        assertEquals(listOf(7_000L), sent.map { command -> (command as Command.Type).targetWaitMs })
    }

    @Test
    fun `refuses waitMs on type without a target`() {
        val answer = tools().type(TypeRequest(text = "hi", waitMs = 5_000))

        val expected = "\"waitMs\" needs a target: add \"into\", \"intoTag\" or \"intoMark\""
        assertEquals(ToolAnswer.InvalidArguments(expected), answer)
        assertEquals(emptyList<Command>(), sent)
    }

    @Test
    fun `refuses waitMs on key without a target`() {
        val keys = listOf(RequestedKey("tab", KeyPress(KeyName.TAB)))

        val answer = tools().key(KeyRequest(keys = keys, waitMs = 5_000))

        val expected = "\"waitMs\" needs a target: add \"on\", \"onTag\" or \"onMark\""
        assertEquals(ToolAnswer.InvalidArguments(expected), answer)
    }

    @Test
    fun `accepts a wait of zero on type without a target`() {
        tools().type(TypeRequest(text = "hi", waitMs = 0))

        assertEquals(listOf<Command>(Command.Type("hi", target = null, window = null, clear = false)), sent)
    }

    @Test
    fun `sends noScroll with a type`() {
        tools().type(TypeRequest(text = "hi", into = "Search", noScroll = true))

        assertEquals(listOf(false), sent.map { command -> (command as Command.Type).scrollIntoView })
    }

    @Test
    fun `sends noScroll with a key`() {
        val keys = listOf(RequestedKey("tab", KeyPress(KeyName.TAB)))

        tools().key(KeyRequest(keys = keys, on = "Search", noScroll = true))

        assertEquals(listOf(false), sent.map { command -> (command as Command.Key).scrollIntoView })
    }
}
