package com.mitsinsar.cdb.agent.input

import com.mitsinsar.cdb.agent.edt.EdtRunner
import com.mitsinsar.cdb.agent.server.ClientLink
import com.mitsinsar.cdb.agent.tree.TreeReader
import com.mitsinsar.cdb.agent.tree.namedNode
import com.mitsinsar.cdb.protocol.request.Command
import com.mitsinsar.cdb.protocol.request.TapTarget
import com.mitsinsar.cdb.protocol.response.AgentError
import com.mitsinsar.cdb.protocol.response.Response.Outcome
import com.mitsinsar.cdb.protocol.tree.NodeState
import com.mitsinsar.cdb.protocol.tree.UiNode
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import java.awt.EventQueue
import java.util.concurrent.CountDownLatch

private const val SEPARATOR_ROLE = "separator"
private const val BELOW_PANE_Y = 300.0
private const val INSIDE_PANE_Y = 50.0
private const val SHORTEST_EDT_TIMEOUT_MS = 1L

class TapCommandTest {
    private val connected = ClientLink { false }
    private val missingRead = completeReadOf(namedNode("Continu"))
    private val input = RecordedInput()

    @Test
    fun `rereads the tree until the element stops being missing`() {
        val treeReader =
            ScriptedTreeReader(listOf(missingRead, missingRead, completeReadOf(continueButton, continueButton)))
        val command = TapCommand(inViewPointerOver(treeReader))

        val outcome = command.handle(Command.Tap(exactText("Continue"), null, TEST_TARGET_WAIT_MS), connected)

        assertTrue((outcome as Outcome.Failure).error is AgentError.Ambiguous, "Outcome: $outcome")
        assertEquals(3, treeReader.readCount)
    }

    @Test
    fun `answers the closest matches after the wait`() {
        val treeReader = ScriptedTreeReader(listOf(missingRead))
        val command = TapCommand(inViewPointerOver(treeReader))

        val outcome = command.handle(Command.Tap(exactText("Continue"), null, TEST_TARGET_WAIT_MS), connected)

        assertEquals(Outcome.Failure(AgentError.NotFound(listOf("Continu"))), outcome)
        assertTrue(treeReader.readCount > 1, "Reads: ${treeReader.readCount}")
    }

    @Test
    fun `does not wait for a marked element`() {
        val treeReader = ScriptedTreeReader(listOf(missingRead))
        val command = TapCommand(inViewPointerOver(treeReader))

        command.handle(Command.Tap(markOn(continueButton), null, TEST_TARGET_WAIT_MS), connected)

        assertEquals(1, treeReader.readCount)
    }

    @Test
    fun `reads once when the wait is zero`() {
        val treeReader = ScriptedTreeReader(listOf(missingRead))
        val command = TapCommand(inViewPointerOver(treeReader))

        command.handle(Command.Tap(exactText("Continue"), window = null), connected)

        assertEquals(1, treeReader.readCount)
    }

    @Test
    fun `refuses a tap on a screen menu bar item with the menu path`() {
        val treeReader = ScriptedTreeReader(listOf(completeReadOf(menuBarNode("View", menuBarNode("Work")))))
        val command = TapCommand(inViewPointerOver(treeReader) { true })

        val outcome = command.handle(Command.Tap(exactText("Work"), window = null), connected)

        val message = "\"Work\" is in the macOS menu bar; use cdb menu \"View\" \"Work\""
        assertEquals(Outcome.Failure(AgentError.BadRequest(message)), outcome)
    }

    @Test
    fun `refuses a screen menu bar item after the wait`() {
        val treeReader = ScriptedTreeReader(listOf(completeReadOf(menuBarNode("View", menuBarNode("Work")))))
        val command = TapCommand(inViewPointerOver(treeReader) { true })

        val outcome = command.handle(Command.Tap(exactText("Work"), null, TEST_TARGET_WAIT_MS), connected)

        val message = "\"Work\" is in the macOS menu bar; use cdb menu \"View\" \"Work\""
        assertEquals(Outcome.Failure(AgentError.BadRequest(message)), outcome)
        assertTrue(treeReader.readCount > 2, "Reads: ${treeReader.readCount}")
    }

    @Test
    fun `refuses a marked screen menu bar item with the menu path`() {
        val work = menuBarNode("Work")
        val treeReader = ScriptedTreeReader(listOf(completeReadOf(menuBarNode("View", work))))
        val command = TapCommand(inViewPointerOver(treeReader) { true })

        val outcome = command.handle(Command.Tap(markOn(work), null, TEST_TARGET_WAIT_MS), connected)

        val message = "\"Work\" is in the macOS menu bar; use cdb menu \"View\" \"Work\""
        assertEquals(Outcome.Failure(AgentError.BadRequest(message)), outcome)
    }

    @Test
    fun `taps the element when it appears during the wait although a menu bar item has its name`() {
        val menuBar = menuBarNode("File", menuBarNode("Continue"))
        val withoutButton = completeReadOf(menuBar)
        val withButtons = completeReadOf(menuBar, continueButton, continueButton)
        val treeReader = ScriptedTreeReader(listOf(withoutButton, withoutButton, withButtons))
        val command = TapCommand(inViewPointerOver(treeReader) { true })

        val outcome = command.handle(Command.Tap(exactText("Continue"), null, TEST_TARGET_WAIT_MS), connected)

        assertTrue((outcome as Outcome.Failure).error is AgentError.Ambiguous, "Outcome: $outcome")
        assertEquals(3, treeReader.readCount)
    }

    @Test
    fun `reports a hidden item of an in-window menu bar as missing`() {
        val treeReader = ScriptedTreeReader(listOf(completeReadOf(menuBarNode("View", menuBarNode("Work")))))
        val command = TapCommand(inViewPointerOver(treeReader))

        val outcome = command.handle(Command.Tap(exactText("Work"), window = null), connected)

        assertTrue((outcome as Outcome.Failure).error is AgentError.NotFound, "Outcome: $outcome")
    }

    @Test
    fun `reports a nameless screen menu bar item as missing`() {
        val separator = menuBarNode(null).copy(role = SEPARATOR_ROLE)
        val treeReader = ScriptedTreeReader(listOf(completeReadOf(menuBarNode("View", separator))))
        val command = TapCommand(inViewPointerOver(treeReader) { true })

        val outcome =
            command.handle(
                Command.Tap(TapTarget.ByRole(SEPARATOR_ROLE, index = null), window = null),
                connected,
            )

        assertTrue((outcome as Outcome.Failure).error is AgentError.NotFound, "Outcome: $outcome")
    }

    @Test
    fun `reports a nameless item straight under the screen menu bar as missing`() {
        val separator = menuBarNode(null).copy(role = SEPARATOR_ROLE)
        val treeReader = ScriptedTreeReader(listOf(completeReadOf(separator)))
        val command = TapCommand(inViewPointerOver(treeReader) { true })

        val outcome =
            command.handle(
                Command.Tap(TapTarget.ByRole(SEPARATOR_ROLE, index = null), window = null),
                connected,
            )

        assertTrue((outcome as Outcome.Failure).error is AgentError.NotFound, "Outcome: $outcome")
    }

    @Test
    fun `does not scroll with scrollIntoView off`() {
        val treeReader = ScriptedTreeReader(listOf(paneReadWithSaveAt(BELOW_PANE_Y)))
        val command = TapCommand(inViewPointerRecordedBy(treeReader, scrollIntoViewOver(treeReader, input)))

        val outcome = command.handle(Command.Tap(exactText("Save"), null, scrollIntoView = false), connected)

        val error = (outcome as Outcome.Failure).error as AgentError.NotFound
        assertEquals(null, error.reason)
        assertEquals(0, input.wheelCount)
    }

    @Test
    fun `does not scroll for a marked target`() {
        val treeReader = ScriptedTreeReader(listOf(paneReadWithSaveAt(BELOW_PANE_Y)))
        val command = TapCommand(inViewPointerRecordedBy(treeReader, scrollIntoViewOver(treeReader, input)))

        val outcome = command.handle(Command.Tap(markOn(saveRowAt(BELOW_PANE_Y)), window = null), connected)

        val error = (outcome as Outcome.Failure).error as AgentError.NotFound
        assertEquals(null, error.reason)
        assertEquals(0, input.wheelCount)
    }

    @Test
    fun `answers still scrolled out when the pane cannot bring it into view`() {
        val treeReader = ScriptedTreeReader(listOf(paneReadWithSaveAt(BELOW_PANE_Y)))
        val command = TapCommand(inViewPointerRecordedBy(treeReader, scrollIntoViewOver(treeReader, input)))

        val outcome = command.handle(Command.Tap(exactText("Save"), window = null), connected)

        assertEquals(Outcome.Failure(stillScrolledOutError(1)), outcome)
        assertEquals(1, input.wheelCount)
    }

    @Test
    fun `answers ambiguous without scrolling when several scrolled out elements match`() {
        val read = paneReadWithSavesAt(BELOW_PANE_Y, BELOW_PANE_Y + 30.0)
        val treeReader = ScriptedTreeReader(listOf(read))
        val command = TapCommand(inViewPointerRecordedBy(treeReader, scrollIntoViewOver(treeReader, input)))

        val outcome = command.handle(Command.Tap(exactText("Save"), window = null), connected)

        val matches = listOf(saveRowAt(BELOW_PANE_Y), saveRowAt(BELOW_PANE_Y + 30.0))
        assertEquals(Outcome.Failure(AgentError.Ambiguous(matches)), outcome)
        assertEquals(0, input.wheelCount)
    }

    @Test
    fun `refuses a screen menu bar item when the target is gone after scrolling`() {
        val menuBar = menuBarNode("View", menuBarNode("Save"))
        val scrolledOut = completeReadOf(menuBar, scrollPane(paneViewport, saveRowAt(BELOW_PANE_Y)))
        val inView = completeReadOf(menuBar, scrollPane(paneViewport, saveRowAt(INSIDE_PANE_Y)))
        val treeReader = ScriptedTreeReader(listOf(scrolledOut, scrolledOut, inView, completeReadOf(menuBar)))
        val inViewPointer =
            InViewPointer(edtTargetPointerOver(treeReader) { true }, scrollIntoViewOver(treeReader, input))

        val outcome = TapCommand(inViewPointer).handle(Command.Tap(exactText("Save"), window = null), connected)

        val message = "\"Save\" is in the macOS menu bar; use cdb menu \"View\" \"Save\""
        assertEquals(Outcome.Failure(AgentError.BadRequest(message)), outcome)
    }

    @Test
    fun `presses nothing when the step outlives its timeout`() {
        val treeReader = ScriptedTreeReader(listOf(paneReadWithSaveAt(BELOW_PANE_Y)))
        val readReleased = CountDownLatch(1)
        val stalledReader =
            TreeReader { _, _ ->
                readReleased.await()
                paneReadWithSaveAt(BELOW_PANE_Y)
            }
        val stalledRunner = EdtRunner(SHORTEST_EDT_TIMEOUT_MS, System::nanoTime)
        val command =
            TapCommand(inViewPointerRecordedBy(treeReader, scrollIntoViewOver(stalledReader, input, stalledRunner)))

        val outcome = command.handle(Command.Tap(exactText("Save"), window = null), connected)
        readReleased.countDown()
        EventQueue.invokeAndWait { }

        assertEquals(Outcome.Failure(AgentError.Timeout(stalledRunner.timeoutMessage)), outcome)
        assertEquals(0, input.wheelCount)
        assertEquals(1, treeReader.readCount)
    }

    private fun inViewPointerRecordedBy(
        treeReader: TreeReader,
        scrollIntoView: ScrollIntoView,
    ): InViewPointer = InViewPointer(edtTargetPointerOver(treeReader), scrollIntoView)

    private fun menuBarNode(
        name: String?,
        vararg children: UiNode,
    ): UiNode = namedNode(name, children.toList()).copy(states = setOf(NodeState.ENABLED, NodeState.IN_MENU_BAR))
}
