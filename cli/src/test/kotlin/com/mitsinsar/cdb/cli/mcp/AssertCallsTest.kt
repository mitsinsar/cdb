package com.mitsinsar.cdb.cli.mcp

import com.mitsinsar.cdb.cli.gesture.SAVE_ELEMENT
import com.mitsinsar.cdb.cli.gesture.TWELVE_MARKS
import com.mitsinsar.cdb.mcp.tools.cdb.AssertRequest
import com.mitsinsar.cdb.mcp.tools.cdb.CheckArguments
import com.mitsinsar.cdb.mcp.tools.cdb.ToolAnswer
import com.mitsinsar.cdb.protocol.request.Command
import com.mitsinsar.cdb.protocol.request.ElementCheck
import com.mitsinsar.cdb.protocol.request.TapTarget
import com.mitsinsar.cdb.protocol.request.TextMatch
import com.mitsinsar.cdb.protocol.response.AgentError
import com.mitsinsar.cdb.protocol.response.CommandResult
import com.mitsinsar.cdb.protocol.tree.NodeState
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.io.TempDir
import java.nio.file.Path

class AssertCallsTest {
    @TempDir
    lateinit var home: Path

    private val harness by lazy { CheckCallsHarness(home) }

    @Test
    fun `sends the check of an assert`() {
        val request = AssertRequest(text = "Volume", check = CheckArguments(value = "50"))

        harness.tools(CommandResult.Asserted(VOLUME_NODE)).assert(request)

        val check = ElementCheck.HasValue("50", TextMatch.EXACT)
        assertEquals(listOf<Command>(Command.Assert(VOLUME_TARGET, check, window = null)), harness.sent)
    }

    @Test
    fun `sends an assert that the element is gone`() {
        harness.tools(CommandResult.Asserted(null)).assert(AssertRequest(text = "Volume", isGone = true))

        assertEquals(listOf<Command>(Command.Assert(VOLUME_TARGET, ElementCheck.Gone, window = null)), harness.sent)
    }

    @Test
    fun `sends an assert that the element exists when no check is given`() {
        harness.tools(CommandResult.Asserted(VOLUME_NODE)).assert(AssertRequest(text = "Volume"))

        assertEquals(listOf<Command>(Command.Assert(VOLUME_TARGET, ElementCheck.Exists, window = null)), harness.sent)
    }

    @Test
    fun `says what an asserted check found`() {
        val request = AssertRequest(text = "Volume", check = CheckArguments(isEnabled = true))

        val answer = harness.tools(CommandResult.Asserted(VOLUME_NODE)).assert(request)

        assertEquals("Asserted push button \"Volume\" is enabled", (answer as ToolAnswer.Succeeded).text)
    }

    @Test
    fun `answers a failed check as a failure with what was found`() {
        val check = ElementCheck.HasValue("60", TextMatch.EXACT)
        val failure = AgentError.CheckFailed(check, VOLUME_NODE)

        val answer = harness.tools(failure).assert(AssertRequest(text = "Volume", check = CheckArguments(value = "60")))

        assertTrue((answer as ToolAnswer.Failed).message.endsWith("found \"50\""), "Answer: $answer")
    }

    @Test
    fun `refuses two check parameters`() {
        val check = CheckArguments(isEnabled = true, isFocused = true)

        val answer =
            harness
                .tools(
                    CommandResult.Asserted(VOLUME_NODE),
                ).assert(AssertRequest(text = "Volume", check = check))

        val expected =
            "Give at most one of \"value\", \"valueContains\", \"valueRegex\", \"enabled\", \"disabled\", " +
                "\"focused\", \"checked\", \"unchecked\", \"selected\" and \"gone\"."
        assertEquals(ToolAnswer.InvalidArguments(expected), answer)
        assertEquals(emptyList<Command>(), harness.sent)
    }

    @Test
    fun `refuses gone together with a check parameter`() {
        val request = AssertRequest(text = "Volume", isGone = true, check = CheckArguments(isChecked = true))

        val answer = harness.tools(CommandResult.Asserted(VOLUME_NODE)).assert(request)

        assertTrue(answer is ToolAnswer.InvalidArguments, "Answer: $answer")
    }

    @Test
    fun `refuses gone with an index naming the mcp parameters`() {
        val request = AssertRequest(text = "Volume", index = 1, isGone = true)

        val answer = harness.tools(CommandResult.Asserted(null)).assert(request)

        val expected = "\"gone\" passes only when no element matches at all, so it takes no \"index\"."
        assertEquals(ToolAnswer.InvalidArguments(expected), answer)
        assertEquals(emptyList<Command>(), harness.sent)
    }

    @Test
    fun `refuses an invalid value pattern naming the mcp parameter`() {
        val request = AssertRequest(text = "Volume", check = CheckArguments(valueRegex = "("))

        val answer = harness.tools(CommandResult.Asserted(VOLUME_NODE)).assert(request)

        assertTrue((answer as ToolAnswer.InvalidArguments).message.startsWith("\"valueRegex\" needs a valid pattern"))
    }

    @Test
    fun `asserts on a numbered element from the last screenshot`() {
        harness.marks.save(harness.notes, TWELVE_MARKS)

        harness
            .tools(
                CommandResult.Asserted(VOLUME_NODE),
            ).assert(AssertRequest(mark = 12, check = CheckArguments(isEnabled = true)))

        val check = ElementCheck.HasState(NodeState.ENABLED, true)
        assertEquals(
            listOf<Command>(Command.Assert(TapTarget.ByMark(12, SAVE_ELEMENT), check, window = null)),
            harness.sent,
        )
    }
}
