package com.mitsinsar.cdb.cli.mcp

import com.mitsinsar.cdb.cli.CliText
import com.mitsinsar.cdb.cli.dump.sampleNode
import com.mitsinsar.cdb.mcp.tools.cdb.FindRequest
import com.mitsinsar.cdb.mcp.tools.cdb.ParameterName
import com.mitsinsar.cdb.mcp.tools.cdb.ToolAnswer
import com.mitsinsar.cdb.mcp.tools.cdb.ToolName
import com.mitsinsar.cdb.protocol.request.Command
import com.mitsinsar.cdb.protocol.request.TapTarget
import com.mitsinsar.cdb.protocol.response.AgentError
import com.mitsinsar.cdb.protocol.response.CommandResult
import com.mitsinsar.cdb.protocol.response.NotFoundReason
import com.mitsinsar.cdb.protocol.tree.WindowTree
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.io.TempDir
import java.nio.file.Path

class FindCallsTest {
    @TempDir
    lateinit var home: Path

    private val harness by lazy { CheckCallsHarness(home) }

    @Test
    fun `sends the role of the elements to find`() {
        harness.tools(CommandResult.Matches(listOf(VOLUME_NODE))).find(FindRequest(role = "check box", index = 1))

        assertEquals(
            listOf<Command>(Command.Find(TapTarget.ByRole("check box", index = 1), window = null)),
            harness.sent,
        )
    }

    @Test
    fun `answers the found elements as lines`() {
        val answer = harness.tools(CommandResult.Matches(listOf(VOLUME_NODE))).find(FindRequest(text = "Volume"))

        val text = (answer as ToolAnswer.Succeeded).text
        assertTrue(text.startsWith("window 0 push button \"Volume\" value=\"50\""), "Text: $text")
    }

    @Test
    fun `answers only the values when asked for values only`() {
        val matches = CommandResult.Matches(listOf(VOLUME_NODE, sampleNode(name = "Other")))

        val answer = harness.tools(matches).find(FindRequest(text = "Volume", valuesOnly = true))

        assertEquals("50\n", (answer as ToolAnswer.Succeeded).text)
    }

    @Test
    fun `answers a find with no match as a failure`() {
        val answer = harness.tools(AgentError.NotFound(closest = listOf("Volume"))).find(FindRequest(text = "Volme"))

        assertTrue(answer is ToolAnswer.Failed, "Answer: $answer")
        assertTrue((answer as ToolAnswer.Failed).message.contains("Closest: \"Volume\""), "Answer: $answer")
    }

    @Test
    fun `hints at the scroll tool's to when find matches only scrolled-out elements`() {
        val miss = AgentError.NotFound(emptyList(), reason = NotFoundReason.ONLY_SCROLLED_OUT, count = 2)

        val answer = harness.tools(miss).find(FindRequest(text = "Volume"))

        val message = (answer as ToolAnswer.Failed).message
        val hint = "2 matches are scrolled out of view; bring one in with the scroll tool with \"to\" \"Volume\""
        assertTrue(message.contains(hint), message)
    }

    @Test
    fun `names the mcp parameters when a find has no selector`() {
        val answer = harness.tools(CommandResult.Matches(emptyList())).find(FindRequest(contains = true))

        val expected = "Give exactly one of \"text\", \"tag\", \"role\", \"at\" or \"mark\"."
        assertEquals(ToolAnswer.InvalidArguments(expected), answer)
        assertEquals(emptyList<Command>(), harness.sent)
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
            sampleNode(
                name = "cdb sample",
                children = listOf(VOLUME_NODE),
            ).copy(role = "frame", bounds = CHECK_WINDOW_BOUNDS)
        val tree = CommandResult.TreeResult(listOf(WindowTree(0, "cdb sample", frame)), hasTestTags = true)

        val answer = harness.tools(tree).find(FindRequest(at = TapTarget.At(50.0, 40.0)))

        assertEquals(listOf<Command>(Command.Dump(window = null)), harness.sent)
        val text = (answer as ToolAnswer.Succeeded).text
        assertEquals("window 0 push button \"Volume\" value=\"50\" 10,20 100.5x40 enabled showing", text)
    }

    @Test
    fun `notes a partial tree when finding at a point`() {
        val frame =
            sampleNode(
                name = "cdb sample",
                children = listOf(VOLUME_NODE),
            ).copy(role = "frame", bounds = CHECK_WINDOW_BOUNDS)
        val tree = CommandResult.TreeResult(listOf(WindowTree(0, "cdb sample", frame)), true, isComplete = false)

        val answer = harness.tools(tree).find(FindRequest(at = SOME_POINT))

        assertTrue((answer as ToolAnswer.Succeeded).text.endsWith(CliText.PARTIAL_TREE), "Answer: $answer")
    }

    @Test
    fun `refuses a point with a text`() {
        val answer =
            harness
                .tools(
                    CommandResult.Matches(listOf(VOLUME_NODE)),
                ).find(FindRequest(text = "Volume", at = SOME_POINT))

        assertEquals(ToolAnswer.InvalidArguments("Give exactly one of \"text\", \"tag\", \"at\" or \"mark\"."), answer)
        assertEquals(emptyList<Command>(), harness.sent)
    }
}
