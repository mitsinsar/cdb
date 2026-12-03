package com.mitsinsar.cdb.agent.input

import com.mitsinsar.cdb.agent.agentErrorOf
import com.mitsinsar.cdb.agent.edt.EdtOutcome
import com.mitsinsar.cdb.protocol.request.TapTarget
import com.mitsinsar.cdb.protocol.request.WindowSelector

internal class SettledClick(
    private val edtTargetPointer: EdtTargetPointer,
    private val recompositionWait: RecompositionWait,
) {
    fun click(
        target: TapTarget,
        window: WindowSelector?,
    ): TargetPoint {
        val mark = recompositionWait.mark()
        val click = clickOnEdt(PointerRequest(target, window, TAP_GESTURE))
        if (click is TargetPoint.Pointed) recompositionWait.awaitRecompositionSince(mark)
        return click
    }

    private fun clickOnEdt(request: PointerRequest): TargetPoint =
        when (val outcome = edtTargetPointer.point(request)) {
            is EdtOutcome.Done -> outcome.value
            EdtOutcome.TimedOut -> TargetPoint.Abandoned
            is EdtOutcome.Failed -> TargetPoint.Refused(agentErrorOf(outcome.error))
        }
}
