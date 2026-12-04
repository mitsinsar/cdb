package com.mitsinsar.cdb.agent.input

import com.mitsinsar.cdb.agent.server.ClientLink
import com.mitsinsar.cdb.agent.tree.namedNode
import com.mitsinsar.cdb.protocol.request.Command
import com.mitsinsar.cdb.protocol.response.AgentError
import com.mitsinsar.cdb.protocol.response.Response.Outcome
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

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
}
