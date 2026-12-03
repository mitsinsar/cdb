package com.mitsinsar.cdb.agent.input

import com.mitsinsar.cdb.agent.edt.EdtOutcome
import com.mitsinsar.cdb.agent.edt.EdtRunner
import com.mitsinsar.cdb.agent.server.ClientLink
import com.mitsinsar.cdb.protocol.response.AgentError
import java.awt.Component

internal const val KEYS_CANCELLED_MESSAGE = "The client disconnected before every key was sent"

internal typealias KeyStep = (Component) -> Unit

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
        component: Component,
        steps: List<KeyStep>,
        client: ClientLink,
    ): KeysSent {
        steps.forEachIndexed { index, step ->
            if (client.hasDisconnected()) return KeysSent.Stopped(AgentError.Timeout(KEYS_CANCELLED_MESSAGE))
            val mark = recompositionWait.mark()
            val sent = keysSentBy(edtRunner.run { step(component) })
            if (sent is KeysSent.Stopped) return sent
            if (index < steps.lastIndex) recompositionWait.awaitRecompositionSince(mark)
        }
        return keysSentBy(edtRunner.run { })
    }

    private fun keysSentBy(outcome: EdtOutcome<Unit>): KeysSent =
        when (outcome) {
            is EdtOutcome.Done -> KeysSent.All
            EdtOutcome.TimedOut -> KeysSent.Stopped(AgentError.Timeout(edtRunner.timeoutMessage))
            is EdtOutcome.Failed -> KeysSent.Stopped(sendingFailed(outcome.error))
        }

    // The error's message is left out: it may describe a key event, and so a character of what was typed.
    private fun sendingFailed(error: Throwable): AgentError =
        AgentError.Internal("Sending key events failed: ${error.javaClass.name}")
}
