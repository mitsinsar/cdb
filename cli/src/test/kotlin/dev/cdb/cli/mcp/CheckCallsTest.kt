package dev.cdb.cli.mcp

import dev.cdb.cli.CliText
import dev.cdb.cli.SELECTOR_FEATURES
import dev.cdb.cli.dump.sampleNode
import dev.cdb.cli.gesture.SAVE_ELEMENT
import dev.cdb.cli.gesture.TWELVE_MARKS
import dev.cdb.cli.marks.MemoryMarkStore
import dev.cdb.client.connection.ClientResult
import dev.cdb.client.samplePortFile
import dev.cdb.client.writePortFile
import dev.cdb.mcp.tools.cdb.AssertRequest
import dev.cdb.mcp.tools.cdb.CheckArguments
import dev.cdb.mcp.tools.cdb.FindRequest
import dev.cdb.mcp.tools.cdb.ParameterName
import dev.cdb.mcp.tools.cdb.ToolAnswer
import dev.cdb.mcp.tools.cdb.ToolName
import dev.cdb.mcp.tools.cdb.WaitRequest
import dev.cdb.protocol.request.COMMAND_ASSERT
import dev.cdb.protocol.request.COMMAND_FIND
import dev.cdb.protocol.request.COMMAND_WAIT
import dev.cdb.protocol.request.Command
import dev.cdb.protocol.request.ElementCheck
import dev.cdb.protocol.request.FEATURE_ELEMENT_CHECKS
import dev.cdb.protocol.request.FEATURE_SELECTOR_MARK
import dev.cdb.protocol.request.SLICE_ONE_COMMANDS
import dev.cdb.protocol.request.TapTarget
import dev.cdb.protocol.request.TextMatch
import dev.cdb.protocol.request.WaitCondition
import dev.cdb.protocol.response.AgentError
import dev.cdb.protocol.response.CommandResult
import dev.cdb.protocol.response.Response
import dev.cdb.protocol.response.WaitOutcome
import dev.cdb.protocol.tree.Bounds
import dev.cdb.protocol.tree.NodeState
import dev.cdb.protocol.tree.WindowTree
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.io.TempDir
import java.nio.file.Path

private val CHECK_COMMANDS = SLICE_ONE_COMMANDS + listOf(COMMAND_FIND, COMMAND_ASSERT, COMMAND_WAIT)
private val CHECK_FEATURES = SELECTOR_FEATURES + FEATURE_ELEMENT_CHECKS + FEATURE_SELECTOR_MARK

class CheckCallsTest {
    @TempDir
    lateinit var home: Path

    private val sent = mutableListOf<Command>()
    private val marks = MemoryMarkStore()
    private val notes = samplePortFile(pid = 101, name = "Notes")
    private val volume = sampleNode(name = "Volume").copy(value = "50")
    private val volumeTarget = TapTarget.ByText("Volume", TextMatch.EXACT, index = null)

    @Test
    fun `sends the role of the elements to find`() {
        tools(CommandResult.Matches(listOf(volume))).find(FindRequest(role = "check box", index = 1))

        assertEquals(listOf<Command>(Command.Find(TapTarget.ByRole("check box", index = 1), window = null)), sent)
    }

    @Test
    fun `answers the found elements as lines`() {
        val answer = tools(CommandResult.Matches(listOf(volume))).find(FindRequest(text = "Volume"))

        val text = (answer as ToolAnswer.Succeeded).text
        assertTrue(text.startsWith("window 0 push button \"Volume\" value=\"50\""), "Text: $text")
    }

    @Test
    fun `answers only the values when asked for values only`() {
        val matches = CommandResult.Matches(listOf(volume, sampleNode(name = "Other")))

        val answer = tools(matches).find(FindRequest(text = "Volume", valuesOnly = true))

        assertEquals("50\n", (answer as ToolAnswer.Succeeded).text)
    }

    @Test
    fun `answers a find with no match as a failure`() {
        val answer = tools(AgentError.NotFound(closest = listOf("Volume"))).find(FindRequest(text = "Volme"))

        assertTrue(answer is ToolAnswer.Failed, "Answer: $answer")
        assertTrue((answer as ToolAnswer.Failed).message.contains("Closest: \"Volume\""), "Answer: $answer")
    }

    @Test
    fun `names the mcp parameters when a find has no selector`() {
        val answer = tools(CommandResult.Matches(emptyList())).find(FindRequest(contains = true))

        val expected = "Give exactly one of \"text\", \"tag\", \"role\", \"at\" or \"mark\"."
        assertEquals(ToolAnswer.InvalidArguments(expected), answer)
        assertEquals(emptyList<Command>(), sent)
    }

    @Test
    fun `sends the check of an assert`() {
        val request = AssertRequest(text = "Volume", check = CheckArguments(value = "50"))

        tools(CommandResult.Asserted(volume)).assert(request)

        val check = ElementCheck.HasValue("50", TextMatch.EXACT)
        assertEquals(listOf<Command>(Command.Assert(volumeTarget, check, window = null)), sent)
    }

    @Test
    fun `sends an assert that the element is gone`() {
        tools(CommandResult.Asserted(null)).assert(AssertRequest(text = "Volume", isGone = true))

        assertEquals(listOf<Command>(Command.Assert(volumeTarget, ElementCheck.Gone, window = null)), sent)
    }

    @Test
    fun `sends an assert that the element exists when no check is given`() {
        tools(CommandResult.Asserted(volume)).assert(AssertRequest(text = "Volume"))

        assertEquals(listOf<Command>(Command.Assert(volumeTarget, ElementCheck.Exists, window = null)), sent)
    }

    @Test
    fun `says what an asserted check found`() {
        val request = AssertRequest(text = "Volume", check = CheckArguments(isEnabled = true))

        val answer = tools(CommandResult.Asserted(volume)).assert(request)

        assertEquals("Asserted push button \"Volume\" is enabled", (answer as ToolAnswer.Succeeded).text)
    }

    @Test
    fun `answers a failed check as a failure with what was found`() {
        val check = ElementCheck.HasValue("60", TextMatch.EXACT)
        val failure = AgentError.CheckFailed(check, volume)

        val answer = tools(failure).assert(AssertRequest(text = "Volume", check = CheckArguments(value = "60")))

        assertTrue((answer as ToolAnswer.Failed).message.endsWith("found \"50\""), "Answer: $answer")
    }

    @Test
    fun `refuses two check parameters`() {
        val check = CheckArguments(isEnabled = true, isFocused = true)

        val answer = tools(CommandResult.Asserted(volume)).assert(AssertRequest(text = "Volume", check = check))

        val expected =
            "Give at most one of \"value\", \"valueContains\", \"valueRegex\", \"enabled\", \"disabled\", " +
                "\"focused\", \"checked\", \"unchecked\", \"selected\" and \"gone\"."
        assertEquals(ToolAnswer.InvalidArguments(expected), answer)
        assertEquals(emptyList<Command>(), sent)
    }

    @Test
    fun `refuses gone together with a check parameter`() {
        val request = AssertRequest(text = "Volume", isGone = true, check = CheckArguments(isChecked = true))

        val answer = tools(CommandResult.Asserted(volume)).assert(request)

        assertTrue(answer is ToolAnswer.InvalidArguments, "Answer: $answer")
    }

    @Test
    fun `refuses gone with an index naming the mcp parameters`() {
        val request = AssertRequest(text = "Volume", index = 1, isGone = true)

        val answer = tools(CommandResult.Asserted(null)).assert(request)

        val expected = "\"gone\" passes only when no element matches at all, so it takes no \"index\"."
        assertEquals(ToolAnswer.InvalidArguments(expected), answer)
        assertEquals(emptyList<Command>(), sent)
    }

    @Test
    fun `refuses an invalid value pattern naming the mcp parameter`() {
        val request = AssertRequest(text = "Volume", check = CheckArguments(valueRegex = "("))

        val answer = tools(CommandResult.Asserted(volume)).assert(request)

        assertTrue((answer as ToolAnswer.InvalidArguments).message.startsWith("\"valueRegex\" needs a valid pattern"))
    }

    @Test
    fun `sends a wait for a state check to hold`() {
        val request = WaitRequest(text = "Volume", check = CheckArguments(isDisabled = true))

        tools(CommandResult.Waited(WaitOutcome.Found(volume))).wait(request)

        val holds = WaitCondition.Holds(volumeTarget, ElementCheck.HasState(NodeState.ENABLED, isExpected = false))
        assertEquals(listOf(holds), sent.map { command -> (command as Command.Wait).condition })
    }

    @Test
    fun `refuses a wait check together with changes naming the mcp parameters`() {
        val request = WaitRequest(text = "Volume", changes = true, check = CheckArguments(isEnabled = true))

        val answer = tools(CommandResult.Asserted(volume)).wait(request)

        assertTrue((answer as ToolAnswer.InvalidArguments).message.contains("\"changes\""), "Answer: $answer")
        assertTrue(answer.message.contains("\"enabled\""), "Answer: $answer")
    }

    @Test
    fun `describes every parameter of find and assert`() {
        val find = describeTool(ToolName.FIND).parameters
        val assertion = describeTool(ToolName.ASSERT).parameters

        assertEquals(
            "Text of the elements to find: an exact match on their name, unless contains is given.",
            find.getValue(ParameterName.TEXT),
        )
        assertTrue(find.containsKey(ParameterName.VALUES_ONLY))
        assertTrue(assertion.keys.containsAll(listOf(ParameterName.GONE, ParameterName.VALUE_REGEX)))
    }

    @Test
    fun `finds the elements at a point`() {
        val frame =
            sampleNode(name = "cdb sample", children = listOf(volume)).copy(role = "frame", bounds = windowBounds)
        val tree = CommandResult.TreeResult(listOf(WindowTree(0, "cdb sample", frame)), hasTestTags = true)

        val answer = tools(tree).find(FindRequest(at = TapTarget.At(50.0, 40.0)))

        assertEquals(listOf<Command>(Command.Dump(window = null)), sent)
        val text = (answer as ToolAnswer.Succeeded).text
        assertEquals("window 0 push button \"Volume\" value=\"50\" 10,20 100.5x40 enabled showing", text)
    }

    @Test
    fun `notes a partial tree when finding at a point`() {
        val frame =
            sampleNode(name = "cdb sample", children = listOf(volume)).copy(role = "frame", bounds = windowBounds)
        val tree = CommandResult.TreeResult(listOf(WindowTree(0, "cdb sample", frame)), true, isComplete = false)

        val answer = tools(tree).find(FindRequest(at = somePoint))

        assertTrue((answer as ToolAnswer.Succeeded).text.endsWith(CliText.PARTIAL_TREE), "Answer: $answer")
    }

    @Test
    fun `refuses a point with a text`() {
        val answer = tools(CommandResult.Matches(listOf(volume))).find(FindRequest(text = "Volume", at = somePoint))

        assertEquals(ToolAnswer.InvalidArguments("Give exactly one of \"text\", \"tag\", \"at\" or \"mark\"."), answer)
        assertEquals(emptyList<Command>(), sent)
    }

    @Test
    fun `asserts on a numbered element from the last screenshot`() {
        marks.save(notes, TWELVE_MARKS)

        tools(CommandResult.Asserted(volume)).assert(AssertRequest(mark = 12, check = CheckArguments(isEnabled = true)))

        val check = ElementCheck.HasState(NodeState.ENABLED, true)
        assertEquals(listOf<Command>(Command.Assert(TapTarget.ByMark(12, SAVE_ELEMENT), check, window = null)), sent)
    }

    @Test
    fun `waits for a numbered element`() {
        marks.save(notes, TWELVE_MARKS)

        tools(CommandResult.Waited(WaitOutcome.Gone)).wait(WaitRequest(mark = 12, gone = true))

        val gone = WaitCondition.Gone(TapTarget.ByMark(12, SAVE_ELEMENT))
        assertEquals(listOf<Command>(Command.Wait(gone, null, 10_000, pollMs = 100, quietForMs = 300)), sent)
    }

    private val windowBounds = Bounds(0.0, 0.0, 900.0, 400.0)
    private val somePoint = TapTarget.At(50.0, 40.0)

    private fun tools(result: CommandResult): CliCdbTools = tools(Response.Outcome.Success(result))

    private fun tools(error: AgentError): CliCdbTools = tools(Response.Outcome.Failure(error))

    private fun tools(outcome: Response.Outcome): CliCdbTools {
        writePortFile(home, notes)
        val info = CommandResult.InfoResult("0.4.0", windowCount = 1, CHECK_COMMANDS, features = CHECK_FEATURES)
        return cliToolsRemembering(home, marks) { command ->
            if (command == Command.Info) return@cliToolsRemembering answered(Response.Outcome.Success(info))
            sent.add(command)
            answered(outcome)
        }
    }

    private fun answered(outcome: Response.Outcome) = ClientResult.Answered(outcome)
}
