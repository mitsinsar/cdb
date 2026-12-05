package com.mitsinsar.cdb.agent.input

import com.mitsinsar.cdb.agent.server.ClientLink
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

private const val SEPARATOR_ROLE = "separator"

class TapCommandTest {
    private val connected = ClientLink { false }
    private val missingRead = completeReadOf(namedNode("Continu"))

    @Test
    fun `rereads the tree until the element stops being missing`() {
        val treeReader =
            ScriptedTreeReader(listOf(missingRead, missingRead, completeReadOf(continueButton, continueButton)))
        val command = TapCommand(edtTargetPointerOver(treeReader))

        val outcome = command.handle(Command.Tap(exactText("Continue"), null, TEST_TARGET_WAIT_MS), connected)

        assertTrue((outcome as Outcome.Failure).error is AgentError.Ambiguous, "Outcome: $outcome")
        assertEquals(3, treeReader.readCount)
    }

    @Test
    fun `answers the closest matches after the wait`() {
        val treeReader = ScriptedTreeReader(listOf(missingRead))
        val command = TapCommand(edtTargetPointerOver(treeReader))

        val outcome = command.handle(Command.Tap(exactText("Continue"), null, TEST_TARGET_WAIT_MS), connected)

        assertEquals(Outcome.Failure(AgentError.NotFound(listOf("Continu"))), outcome)
        assertTrue(treeReader.readCount > 1, "Reads: ${treeReader.readCount}")
    }

    @Test
    fun `does not wait for a marked element`() {
        val treeReader = ScriptedTreeReader(listOf(missingRead))
        val command = TapCommand(edtTargetPointerOver(treeReader))

        command.handle(Command.Tap(markOn(continueButton), null, TEST_TARGET_WAIT_MS), connected)

        assertEquals(1, treeReader.readCount)
    }

    @Test
    fun `reads once when the wait is zero`() {
        val treeReader = ScriptedTreeReader(listOf(missingRead))
        val command = TapCommand(edtTargetPointerOver(treeReader))

        command.handle(Command.Tap(exactText("Continue"), window = null), connected)

        assertEquals(1, treeReader.readCount)
    }

    @Test
    fun `refuses a tap on a screen menu bar item with the menu path`() {
        val treeReader = ScriptedTreeReader(listOf(completeReadOf(menuBarNode("View", menuBarNode("Work")))))
        val command = TapCommand(edtTargetPointerOver(treeReader) { true })

        val outcome = command.handle(Command.Tap(exactText("Work"), window = null), connected)

        val message = "\"Work\" is in the macOS menu bar; use cdb menu \"View\" \"Work\""
        assertEquals(Outcome.Failure(AgentError.BadRequest(message)), outcome)
    }

    @Test
    fun `refuses a screen menu bar item after the wait`() {
        val treeReader = ScriptedTreeReader(listOf(completeReadOf(menuBarNode("View", menuBarNode("Work")))))
        val command = TapCommand(edtTargetPointerOver(treeReader) { true })

        val outcome = command.handle(Command.Tap(exactText("Work"), null, TEST_TARGET_WAIT_MS), connected)

        val message = "\"Work\" is in the macOS menu bar; use cdb menu \"View\" \"Work\""
        assertEquals(Outcome.Failure(AgentError.BadRequest(message)), outcome)
        assertTrue(treeReader.readCount > 2, "Reads: ${treeReader.readCount}")
    }

    @Test
    fun `refuses a marked screen menu bar item with the menu path`() {
        val work = menuBarNode("Work")
        val treeReader = ScriptedTreeReader(listOf(completeReadOf(menuBarNode("View", work))))
        val command = TapCommand(edtTargetPointerOver(treeReader) { true })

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
        val command = TapCommand(edtTargetPointerOver(treeReader) { true })

        val outcome = command.handle(Command.Tap(exactText("Continue"), null, TEST_TARGET_WAIT_MS), connected)

        assertTrue((outcome as Outcome.Failure).error is AgentError.Ambiguous, "Outcome: $outcome")
        assertEquals(3, treeReader.readCount)
    }

    @Test
    fun `reports a hidden item of an in-window menu bar as missing`() {
        val treeReader = ScriptedTreeReader(listOf(completeReadOf(menuBarNode("View", menuBarNode("Work")))))
        val command = TapCommand(edtTargetPointerOver(treeReader))

        val outcome = command.handle(Command.Tap(exactText("Work"), window = null), connected)

        assertTrue((outcome as Outcome.Failure).error is AgentError.NotFound, "Outcome: $outcome")
    }

    @Test
    fun `reports a nameless screen menu bar item as missing`() {
        val separator = menuBarNode(null).copy(role = SEPARATOR_ROLE)
        val treeReader = ScriptedTreeReader(listOf(completeReadOf(menuBarNode("View", separator))))
        val command = TapCommand(edtTargetPointerOver(treeReader) { true })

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
        val command = TapCommand(edtTargetPointerOver(treeReader) { true })

        val outcome =
            command.handle(
                Command.Tap(TapTarget.ByRole(SEPARATOR_ROLE, index = null), window = null),
                connected,
            )

        assertTrue((outcome as Outcome.Failure).error is AgentError.NotFound, "Outcome: $outcome")
    }

    private fun menuBarNode(
        name: String?,
        vararg children: UiNode,
    ): UiNode = namedNode(name, children.toList()).copy(states = setOf(NodeState.ENABLED, NodeState.IN_MENU_BAR))
}
