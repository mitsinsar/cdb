package com.mitsinsar.cdb.agent.input

import com.mitsinsar.cdb.agent.edt.EdtOutcome
import com.mitsinsar.cdb.protocol.request.TapTarget

internal sealed interface Pointing {
    data class Final(
        val point: TargetPoint,
    ) : Pointing

    data object NeedsScroll : Pointing
}

internal sealed interface PairPointing {
    data class Final(
        val pair: TargetPair,
    ) : PairPointing

    data class NeedsScroll(
        val end: TapTarget,
    ) : PairPointing
}

internal fun isWaitablePointingMiss(pointing: Pointing): Boolean =
    pointing is Pointing.Final && isWaitablePointMiss(pointing.point)

internal fun pointingAfterWait(outcome: EdtOutcome<Pointing>): EdtOutcome<Pointing> {
    val final = (outcome as? EdtOutcome.Done)?.value as? Pointing.Final ?: return outcome
    return EdtOutcome.Done(Pointing.Final(answerAfterWait(final.point)))
}

internal fun isWaitablePairPointingMiss(pointing: PairPointing): Boolean =
    pointing is PairPointing.Final && isWaitablePairMiss(pointing.pair)
