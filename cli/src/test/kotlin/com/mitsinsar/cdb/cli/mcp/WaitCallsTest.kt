package com.mitsinsar.cdb.cli.mcp

import com.mitsinsar.cdb.cli.gesture.SAVE_ELEMENT
import com.mitsinsar.cdb.cli.gesture.TWELVE_MARKS
import com.mitsinsar.cdb.mcp.tools.cdb.CheckArguments
import com.mitsinsar.cdb.mcp.tools.cdb.ToolAnswer
import com.mitsinsar.cdb.mcp.tools.cdb.WaitRequest
import com.mitsinsar.cdb.protocol.request.Command
import com.mitsinsar.cdb.protocol.request.ElementCheck
import com.mitsinsar.cdb.protocol.request.TapTarget
import com.mitsinsar.cdb.protocol.request.WaitCondition
import com.mitsinsar.cdb.protocol.response.CommandResult
import com.mitsinsar.cdb.protocol.response.WaitOutcome
import com.mitsinsar.cdb.protocol.tree.NodeState
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.io.TempDir
import java.nio.file.Path

class WaitCallsTest {
    @TempDir
    lateinit var home: Path

    private val harness by lazy { CheckCallsHarness(home) }

    @Test
    fun `sends a wait for a state check to hold`() {
        val request = WaitRequest(text = "Volume", check = CheckArguments(isDisabled = true))

        harness.tools(CommandResult.Waited(WaitOutcome.Found(VOLUME_NODE))).wait(request)

        val holds = WaitCondition.Holds(VOLUME_TARGET, ElementCheck.HasState(NodeState.ENABLED, isExpected = false))
        assertEquals(listOf(holds), harness.sent.map { command -> (command as Command.Wait).condition })
    }

    @Test
    fun `refuses a wait check together with changes naming the mcp parameters`() {
        val request = WaitRequest(text = "Volume", changes = true, check = CheckArguments(isEnabled = true))

        val answer = harness.tools(CommandResult.Asserted(VOLUME_NODE)).wait(request)

        assertTrue((answer as ToolAnswer.InvalidArguments).message.contains("\"changes\""), "Answer: $answer")
        assertTrue(answer.message.contains("\"enabled\""), "Answer: $answer")
    }

    @Test
    fun `waits for a numbered element`() {
        harness.marks.save(harness.notes, TWELVE_MARKS)

        harness.tools(CommandResult.Waited(WaitOutcome.Gone)).wait(WaitRequest(mark = 12, gone = true))

        val gone = WaitCondition.Gone(TapTarget.ByMark(12, SAVE_ELEMENT))
        assertEquals(listOf<Command>(Command.Wait(gone, null, 10_000, pollMs = 100, quietForMs = 300)), harness.sent)
    }
}
