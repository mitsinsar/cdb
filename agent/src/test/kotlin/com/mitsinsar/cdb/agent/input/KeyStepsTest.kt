package com.mitsinsar.cdb.agent.input

import com.mitsinsar.cdb.agent.edt.EDT_TIMEOUT_MS
import com.mitsinsar.cdb.agent.edt.EdtRunner
import com.mitsinsar.cdb.agent.server.ClientLink
import com.mitsinsar.cdb.agent.wait.RecomposerRead
import com.mitsinsar.cdb.protocol.response.AgentError
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

class KeyStepsTest {
    private val keySteps =
        KeySteps(
            EdtRunner(EDT_TIMEOUT_MS, System::nanoTime),
            RecompositionWait({ RecomposerRead.Unavailable }, System::nanoTime, sleepNanos = {}),
        )
    private val stepsRun = mutableListOf<String>()

    @Test
    fun `stops sending keys when the client disconnects`() {
        val sent = keySteps.send(listOf(recordingStep("first")), ClientLink { true })

        assertEquals(KeysSent.Stopped(AgentError.Timeout(KEYS_CANCELLED_MESSAGE)), sent)
        assertEquals(emptyList<String>(), stepsRun)
    }

    @Test
    fun `stops after a failed step`() {
        val failingStep: KeyStep = { _ -> error("The app refused the key") }

        val sent = keySteps.send(listOf(failingStep, recordingStep("second")), ClientLink { false })

        assertEquals(
            KeysSent.Stopped(AgentError.Internal("Sending key events failed: java.lang.IllegalStateException")),
            sent,
        )
        assertEquals(emptyList<String>(), stepsRun)
    }

    @Test
    fun `stops with the error of a refused step`() {
        val refusal = AgentError.BadRequest("\"Work\" is disabled")
        val refusingStep: KeyStep = { _ -> KeyStepResult.Refused(refusal) }

        val sent = keySteps.send(listOf(refusingStep, recordingStep("second")), ClientLink { false })

        assertEquals(KeysSent.Stopped(refusal), sent)
        assertEquals(emptyList<String>(), stepsRun)
    }

    private fun recordingStep(name: String): KeyStep = pressStep { stepsRun.add(name) }
}
