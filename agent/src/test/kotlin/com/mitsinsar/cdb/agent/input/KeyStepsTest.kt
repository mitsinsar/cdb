package com.mitsinsar.cdb.agent.input

import com.mitsinsar.cdb.agent.edt.EDT_TIMEOUT_MS
import com.mitsinsar.cdb.agent.edt.EdtRunner
import com.mitsinsar.cdb.agent.server.ClientLink
import com.mitsinsar.cdb.agent.wait.RecomposerRead
import com.mitsinsar.cdb.protocol.response.AgentError
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test
import java.awt.Component

class KeyStepsTest {
    private val component = object : Component() {}
    private val keySteps =
        KeySteps(
            EdtRunner(EDT_TIMEOUT_MS, System::nanoTime),
            RecompositionWait({ RecomposerRead.Unavailable }, System::nanoTime, sleepNanos = {}),
        )
    private val stepsRun = mutableListOf<String>()

    @Test
    fun `stops sending keys when the client disconnects`() {
        val sent = keySteps.send(component, listOf(recordingStep("first")), ClientLink { true })

        assertEquals(KeysSent.Stopped(AgentError.Timeout(KEYS_CANCELLED_MESSAGE)), sent)
        assertEquals(emptyList<String>(), stepsRun)
    }

    @Test
    fun `stops after a failed step`() {
        val failingStep: KeyStep = { error("The app refused the key") }

        val sent = keySteps.send(component, listOf(failingStep, recordingStep("second")), ClientLink { false })

        assertEquals(
            KeysSent.Stopped(AgentError.Internal("Sending key events failed: java.lang.IllegalStateException")),
            sent,
        )
        assertEquals(emptyList<String>(), stepsRun)
    }

    private fun recordingStep(name: String): KeyStep = { stepsRun.add(name) }
}
