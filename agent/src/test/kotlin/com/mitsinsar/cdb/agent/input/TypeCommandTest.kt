package com.mitsinsar.cdb.agent.input

import com.mitsinsar.cdb.agent.edt.EDT_TIMEOUT_MS
import com.mitsinsar.cdb.agent.edt.EdtRunner
import com.mitsinsar.cdb.agent.server.ClientLink
import com.mitsinsar.cdb.agent.tree.namedNode
import com.mitsinsar.cdb.agent.wait.RecomposerRead
import com.mitsinsar.cdb.protocol.request.Command
import com.mitsinsar.cdb.protocol.request.KeyModifier
import com.mitsinsar.cdb.protocol.request.KeyName
import com.mitsinsar.cdb.protocol.request.KeyPress
import com.mitsinsar.cdb.protocol.response.AgentError
import com.mitsinsar.cdb.protocol.response.CommandResult
import com.mitsinsar.cdb.protocol.response.Response.Outcome
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import java.awt.Component
import java.awt.event.KeyEvent

private const val SECRET_TEXT = "hunter2"
private const val SCROLLED_STEPS = 3
private val selectAll = KeyPress(KeyName.A, setOf(KeyModifier.META))

class TypeCommandTest {
    private val component = object : Component() {}
    private val focusedComponent = FocusFinder { FocusLookup.Found(component, node = null) }
    private val connectedClient = ClientLink { false }
    private val keySteps =
        KeySteps(
            EdtRunner(EDT_TIMEOUT_MS, System::nanoTime),
            RecompositionWait({ RecomposerRead.Unavailable }, System::nanoTime, sleepNanos = {}),
        )

    @Test
    fun `leaves the typed text out of the error when sending a key fails`() {
        // Stands for a failure whose message echoes what was being typed.
        val refusingSender =
            KeySender({ error("Cannot post $SECRET_TEXT") }, selectAll)
        val command = TypeCommand(focusedComponent, keySteps, refusingSender)

        val outcome = command.handle(Command.Type(SECRET_TEXT, target = null, window = null), connectedClient)

        val error = (outcome as Outcome.Failure).error
        assertFalse(error.toString().contains(SECRET_TEXT), "Error: $error")
    }

    @Test
    fun `reports the steps scrolled to reach the element`() {
        val scrolledToComponent = FocusFinder { FocusLookup.Found(component, node = null, SCROLLED_STEPS) }
        val command = TypeCommand(scrolledToComponent, keySteps, KeySender({ }, selectAll))

        val outcome = command.handle(Command.Type("ab", target = null, window = null), connectedClient)

        assertEquals(Outcome.Success(CommandResult.Typed(node = null, 2, SCROLLED_STEPS)), outcome)
    }

    @Test
    fun `refuses a text longer than the typing limit`() {
        val sentEvents = mutableListOf<KeyEvent>()
        val command = TypeCommand(focusedComponent, keySteps, KeySender(sentEvents::add, selectAll))

        val outcome =
            command.handle(
                Command.Type("a".repeat(MAX_TYPE_UNITS + 1), target = null, window = null),
                connectedClient,
            )

        assertTrue((outcome as Outcome.Failure).error is AgentError.BadRequest, "Outcome: $outcome")
        assertEquals(emptyList<KeyEvent>(), sentEvents)
    }

    @Test
    fun `clears without typing when the text is empty`() {
        val sentEvents = mutableListOf<KeyEvent>()
        val command = TypeCommand(focusedComponent, keySteps, KeySender(sentEvents::add, selectAll))

        val outcome = command.handle(Command.Type("", target = null, window = null, clear = true), connectedClient)

        assertEquals(Outcome.Success(CommandResult.Typed(node = null, characterCount = 0)), outcome)
        assertEquals(keysOf(clearingEvents()), keysOf(sentEvents))
    }

    private fun clearingEvents(): List<KeyEvent> {
        val events = mutableListOf<KeyEvent>()
        val sender = KeySender(events::add, selectAll)
        sender.selectAll(component)
        sender.press(component, KeyPress(KeyName.BACKSPACE))
        return events
    }

    private fun keysOf(events: List<KeyEvent>): List<String> =
        events.map { event -> "${event.id} ${event.keyCode} ${event.modifiersEx}" }

    @Test
    fun `rereads the tree until the field to type into stops being missing`() {
        val missingRead = completeReadOf(namedNode("Nam", role = "text"))
        val nameField = namedNode("Name", role = "text")
        val treeReader = ScriptedTreeReader(listOf(missingRead, missingRead, completeReadOf(nameField, nameField)))
        val command = TypeCommand(focusOwnerOver(treeReader), keySteps, KeySender({ }, selectAll))
        val type = Command.Type("Ada", exactText("Name"), window = null, targetWaitMs = TEST_TARGET_WAIT_MS)

        val outcome = command.handle(type, connectedClient)

        assertTrue((outcome as Outcome.Failure).error is AgentError.Ambiguous, "Outcome: $outcome")
        assertEquals(3, treeReader.readCount)
    }
}
