package com.mitsinsar.cdb.cli.input

import com.mitsinsar.cdb.cli.NO_TARGET_WAIT_MS
import com.mitsinsar.cdb.cli.TargetWaitText
import com.mitsinsar.cdb.cli.marks.TargetDraft

internal data class TargetWaitNames(
    val wait: String,
    val targets: InputTargetNames,
)

internal sealed interface TargetWaitChoice {
    data class Chosen(
        val waitMs: Long,
    ) : TargetWaitChoice

    data class Invalid(
        val problem: String,
    ) : TargetWaitChoice
}

internal fun chooseTargetWait(
    requestedMs: Long?,
    target: TargetDraft?,
    names: TargetWaitNames,
): TargetWaitChoice {
    if (target != null) return TargetWaitChoice.Chosen(targetWaitOrDefault(requestedMs))
    if (!asksToWait(requestedMs)) return TargetWaitChoice.Chosen(NO_TARGET_WAIT_MS)
    return TargetWaitChoice.Invalid(TargetWaitText.needsTarget(names.wait, names.targets))
}
