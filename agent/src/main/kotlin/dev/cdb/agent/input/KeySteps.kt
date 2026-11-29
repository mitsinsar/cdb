package dev.cdb.agent.input

import dev.cdb.agent.edt.EdtOutcome
import dev.cdb.agent.edt.EdtRunner
import dev.cdb.protocol.response.AgentError
import dev.cdb.protocol.response.CommandResult
import dev.cdb.protocol.response.Response.Outcome
import java.awt.Component

internal typealias KeyStep = (Component) -> Unit

internal class KeySteps(
    private val edtRunner: EdtRunner,
    private val recompositionWait: RecompositionWait,
) {
    fun run(
        component: Component,
        steps: List<KeyStep>,
        result: CommandResult,
    ): Outcome =
        when (val outcome = sendThenAwaitDispatch(component, steps)) {
            is EdtOutcome.Done -> Outcome.Success(result)
            EdtOutcome.TimedOut -> Outcome.Failure(AgentError.Timeout(edtRunner.timeoutMessage))
            is EdtOutcome.Failed -> Outcome.Failure(sendingFailed(outcome.error))
        }

    private fun sendThenAwaitDispatch(
        component: Component,
        steps: List<KeyStep>,
    ): EdtOutcome<Unit> {
        steps.forEachIndexed { index, step ->
            val mark = recompositionWait.mark()
            val outcome = edtRunner.run { step(component) }
            if (outcome !is EdtOutcome.Done) return outcome
            if (index < steps.lastIndex) recompositionWait.awaitRecompositionSince(mark)
        }
        return edtRunner.run { }
    }

    // The error's message is left out: it may describe a key event, and so a character of what was typed.
    private fun sendingFailed(error: Throwable): AgentError =
        AgentError.Internal("Sending key events failed: ${error.javaClass.name}")
}
