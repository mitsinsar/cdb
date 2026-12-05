package com.mitsinsar.cdb.agent.input

import com.mitsinsar.cdb.agent.edt.EdtOutcome
import com.mitsinsar.cdb.agent.edt.EdtRun
import com.mitsinsar.cdb.agent.edt.EdtRunner
import com.mitsinsar.cdb.agent.server.ClientLink
import com.mitsinsar.cdb.protocol.response.AgentError

internal const val KEYS_CANCELLED_MESSAGE = "The client disconnected before every key was sent"

internal typealias KeyStep = (EdtRun) -> KeyStepResult

internal sealed interface KeyStepResult {
    data object Sent : KeyStepResult

    data class Refused(
        val error: AgentError,
    ) : KeyStepResult
}

internal fun pressStep(press: () -> Unit): KeyStep =
    { _ ->
        press()
        KeyStepResult.Sent
    }

internal sealed interface KeysSent {
    data object All : KeysSent

    data class Stopped(
        val error: AgentError,
    ) : KeysSent
}

internal class KeySteps(
    private val edtRunner: EdtRunner,
    private val recompositionWait: RecompositionWait,
) {
    fun send(
        steps: List<KeyStep>,
        client: ClientLink,
    ): KeysSent {
        steps.forEachIndexed { index, step ->
            if (client.hasDisconnected()) return KeysSent.Stopped(AgentError.Timeout(KEYS_CANCELLED_MESSAGE))
            val mark = recompositionWait.mark()
            val sent = keysSentBy(edtRunner.run(step))
            if (sent is KeysSent.Stopped) return sent
            if (index < steps.lastIndex) recompositionWait.awaitRecompositionSince(mark)
        }
        return keysSentBy(edtRunner.run { KeyStepResult.Sent })
    }

    private fun keysSentBy(outcome: EdtOutcome<KeyStepResult>): KeysSent =
        when (outcome) {
            is EdtOutcome.Done -> keysSentAfter(outcome.value)
            EdtOutcome.TimedOut -> KeysSent.Stopped(AgentError.Timeout(edtRunner.timeoutMessage))
            is EdtOutcome.Failed -> KeysSent.Stopped(sendingFailed(outcome.error))
        }

    private fun keysSentAfter(result: KeyStepResult): KeysSent =
        when (result) {
            KeyStepResult.Sent -> KeysSent.All
            is KeyStepResult.Refused -> KeysSent.Stopped(result.error)
        }

    // The error's message is left out: it may describe a key event, and so a character of what was typed.
    private fun sendingFailed(error: Throwable): AgentError =
        AgentError.Internal("Sending key events failed: ${error.javaClass.name}")
}
