package dev.cdb.agent.input

import dev.cdb.agent.edt.EDT_TIMEOUT_MS
import dev.cdb.agent.edt.EdtRunner
import dev.cdb.agent.server.ClientLink
import dev.cdb.agent.wait.RecomposerRead
import dev.cdb.protocol.request.Command
import dev.cdb.protocol.request.KeyModifier
import dev.cdb.protocol.request.KeyName
import dev.cdb.protocol.request.KeyPress
import dev.cdb.protocol.response.AgentError
import dev.cdb.protocol.response.CommandResult
import dev.cdb.protocol.response.Response.Outcome
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import java.awt.Component
import java.awt.event.KeyEvent

private const val SECRET_TEXT = "hunter2"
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
}
