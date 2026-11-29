package dev.cdb.agent.input

import dev.cdb.agent.edt.EDT_TIMEOUT_MS
import dev.cdb.agent.edt.EdtRunner
import dev.cdb.agent.server.ClientLink
import dev.cdb.agent.wait.RecomposerRead
import dev.cdb.protocol.request.Command
import dev.cdb.protocol.request.KeyModifier
import dev.cdb.protocol.request.KeyName
import dev.cdb.protocol.request.KeyPress
import dev.cdb.protocol.response.Response.Outcome
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Test
import java.awt.Component

private const val SECRET_TEXT = "hunter2"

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
            KeySender({ error("Cannot post $SECRET_TEXT") }, KeyPress(KeyName.A, setOf(KeyModifier.META)))
        val command = TypeCommand(focusedComponent, keySteps, refusingSender)

        val outcome = command.handle(Command.Type(SECRET_TEXT, target = null, window = null), connectedClient)

        val error = (outcome as Outcome.Failure).error
        assertFalse(error.toString().contains(SECRET_TEXT), "Error: $error")
    }
}
