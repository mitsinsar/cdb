package dev.cdb.agent.input

import dev.cdb.agent.edt.EdtOutcome
import dev.cdb.agent.edt.EdtRunner
import dev.cdb.agent.internalErrorOf
import dev.cdb.protocol.request.Command

internal class SettledClick(
    private val edtRunner: EdtRunner,
    private val targetClicker: TargetClicker,
    private val recompositionWait: RecompositionWait,
) {
    fun click(tap: Command.Tap): TargetClick {
        val mark = recompositionWait.mark()
        val click = clickOnEdt(tap)
        if (click is TargetClick.Clicked) recompositionWait.awaitRecompositionSince(mark)
        return click
    }

    private fun clickOnEdt(tap: Command.Tap): TargetClick =
        when (val outcome = edtRunner.run { run -> targetClicker.click(tap, run) }) {
            is EdtOutcome.Done -> outcome.value
            EdtOutcome.TimedOut -> TargetClick.Abandoned
            is EdtOutcome.Failed -> TargetClick.Refused(internalErrorOf(outcome.error))
        }
}
