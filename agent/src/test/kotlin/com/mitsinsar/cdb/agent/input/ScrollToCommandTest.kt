package com.mitsinsar.cdb.agent.input

import com.mitsinsar.cdb.agent.server.ClientLink
import com.mitsinsar.cdb.agent.tree.TreeReader
import com.mitsinsar.cdb.agent.tree.namedNode
import com.mitsinsar.cdb.protocol.request.Command
import com.mitsinsar.cdb.protocol.request.TapTarget
import com.mitsinsar.cdb.protocol.request.TextMatch
import com.mitsinsar.cdb.protocol.response.AgentError
import com.mitsinsar.cdb.protocol.response.CommandResult
import com.mitsinsar.cdb.protocol.response.Response.Outcome
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

private const val BELOW_PANE_Y = 300.0
private const val NEARER_BELOW_PANE_Y = 200.0
private const val INSIDE_PANE_Y = 50.0
private const val CLIPPED_BY_PANE_Y = 90.0
private const val STAYING_READS_PAST_RECHECK = 30

class ScrollToCommandTest {
    private val connected = ClientLink { false }
    private val input = RecordedInput()

    @Test
    fun `scrolls the pane until the element is in view`() {
        val reads = listOf(BELOW_PANE_Y, NEARER_BELOW_PANE_Y, INSIDE_PANE_Y).map(::paneReadWithSaveAt)
        val command = commandOver(ScriptedTreeReader(reads))

        val outcome = command.handle(scrollTo(exactText("Save")), connected)

        assertEquals(Outcome.Success(CommandResult.ScrolledTo(saveRowAt(INSIDE_PANE_Y), 2)), outcome)
        assertEquals(2, input.wheelCount)
    }

    @Test
    fun `keeps to the indexed match in tree order while earlier matches scroll in`() {
        val reads =
            listOf(
                paneReadWithSavesAt(110.0, 140.0, 170.0),
                paneReadWithSavesAt(80.0, 110.0, 140.0),
                paneReadWithSavesAt(30.0, 60.0, 90.0),
            )
        val command = commandOver(ScriptedTreeReader(reads))

        val outcome = command.handle(scrollTo(TapTarget.ByText("Save", TextMatch.EXACT, index = 1)), connected)

        assertEquals(Outcome.Success(CommandResult.ScrolledTo(saveRowAt(60.0), 2)), outcome)
    }

    @Test
    fun `answers zero steps for an element already in view`() {
        val command = commandOver(ScriptedTreeReader(listOf(paneReadWithSaveAt(INSIDE_PANE_Y))))

        val outcome = command.handle(scrollTo(exactText("Save")), connected)

        assertEquals(Outcome.Success(CommandResult.ScrolledTo(saveRowAt(INSIDE_PANE_Y), 0)), outcome)
        assertEquals(0, input.wheelCount)
    }

    @Test
    fun `answers still scrolled out when the pane cannot bring it into view`() {
        val command = commandOver(ScriptedTreeReader(listOf(paneReadWithSaveAt(BELOW_PANE_Y))))

        val outcome = command.handle(scrollTo(exactText("Save")), connected)

        assertEquals(Outcome.Failure(stillScrolledOutError(1)), outcome)
    }

    @Test
    fun `keeps going when the element moves after it seemed to stay put`() {
        val reads = listOf(BELOW_PANE_Y, BELOW_PANE_Y, BELOW_PANE_Y, INSIDE_PANE_Y).map(::paneReadWithSaveAt)
        val command = commandOver(ScriptedTreeReader(reads))

        val outcome = command.handle(scrollTo(exactText("Save")), connected)

        assertEquals(Outcome.Success(CommandResult.ScrolledTo(saveRowAt(INSIDE_PANE_Y), 1)), outcome)
    }

    @Test
    fun `answers still scrolled out when the element moves only after the checks run out`() {
        val stayingReads = List(STAYING_READS_PAST_RECHECK) { paneReadWithSaveAt(BELOW_PANE_Y) }
        val command = commandOver(ScriptedTreeReader(stayingReads + paneReadWithSaveAt(INSIDE_PANE_Y)))

        val outcome = command.handle(scrollTo(exactText("Save")), connected)

        assertEquals(Outcome.Failure(stillScrolledOutError(1)), outcome)
    }

    @Test
    fun `answers still scrolled out at the maximum steps`() {
        val reads = listOf(BELOW_PANE_Y, NEARER_BELOW_PANE_Y, INSIDE_PANE_Y).map(::paneReadWithSaveAt)
        val command = commandOver(ScriptedTreeReader(reads))

        val outcome = command.handle(scrollTo(exactText("Save")).copy(maxSteps = 1), connected)

        assertEquals(Outcome.Failure(stillScrolledOutError(1)), outcome)
    }

    @Test
    fun `stops scrolling when the client disconnects`() {
        val command = commandOver(ScriptedTreeReader(listOf(paneReadWithSaveAt(BELOW_PANE_Y))))

        val outcome = command.handle(scrollTo(exactText("Save")), ClientLink { true })

        val message = "The client disconnected after 0 steps of scrolling an element into view"
        assertEquals(Outcome.Failure(AgentError.Timeout(message)), outcome)
        assertEquals(0, input.wheelCount)
    }

    @Test
    fun `waits for the element to appear`() {
        val missing = completeReadOf(namedNode("Cancel"))
        val treeReader = ScriptedTreeReader(listOf(missing, missing, paneReadWithSaveAt(INSIDE_PANE_Y)))
        val command = commandOver(treeReader)

        val outcome = command.handle(scrollTo(exactText("Save")), connected)

        assertEquals(Outcome.Success(CommandResult.ScrolledTo(saveRowAt(INSIDE_PANE_Y), 0)), outcome)
        assertEquals(3, treeReader.readCount)
    }

    @Test
    fun `refuses to scroll to a partly clipped mark`() {
        val command = commandOver(ScriptedTreeReader(listOf(paneReadWithSaveAt(CLIPPED_BY_PANE_Y))))

        val outcome = command.handle(scrollTo(markOn(saveRowAt(CLIPPED_BY_PANE_Y))), connected)

        val message =
            "Marked element 1 is not fully in view, and a mark can't be followed while scrolling. " +
                "Use its text instead: \"Save\""
        assertEquals(Outcome.Failure(AgentError.BadRequest(message)), outcome)
        assertEquals(0, input.wheelCount)
    }

    @Test
    fun `escapes the name it quotes when refusing a partly clipped mark`() {
        val row = saveRowAt(CLIPPED_BY_PANE_Y).copy(name = "Say \"hi\"")
        val command = commandOver(ScriptedTreeReader(listOf(completeReadOf(scrollPane(paneViewport, row)))))

        val outcome = command.handle(scrollTo(markOn(row)), connected)

        val message =
            "Marked element 1 is not fully in view, and a mark can't be followed while scrolling. " +
                "Use its text instead: \"Say \\\"hi\\\"\""
        assertEquals(Outcome.Failure(AgentError.BadRequest(message)), outcome)
    }

    @Test
    fun `refuses window coordinates before reading the tree`() {
        val command = commandOver { _, _ -> error("The tree must not be read for a refused scroll") }

        val outcome = command.handle(scrollTo(TapTarget.At(1.0, 2.0)), connected)

        assertEquals(Outcome.Failure(AgentError.BadRequest(SCROLL_TO_POINT_REFUSED_MESSAGE)), outcome)
    }

    private fun commandOver(treeReader: TreeReader): ScrollToCommand =
        ScrollToCommand(scrollIntoViewOver(treeReader, input), instantTargetWait())

    private fun scrollTo(target: TapTarget): Command.ScrollTo =
        Command.ScrollTo(target, window = null, targetWaitMs = TEST_TARGET_WAIT_MS)
}
