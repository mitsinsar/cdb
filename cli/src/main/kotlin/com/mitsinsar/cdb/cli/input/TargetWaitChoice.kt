package com.mitsinsar.cdb.cli.input

import com.mitsinsar.cdb.cli.TargetWaitText
import com.mitsinsar.cdb.cli.marks.TargetDraft
import com.mitsinsar.cdb.protocol.request.NO_TARGET_WAIT_MS

internal data class TargetWaitNames(
    val wait: String,
    val targets: InputTargetNames,
    val otherTargets: List<InputTargetNames> = emptyList(),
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
    return TargetWaitChoice.Invalid(TargetWaitText.needsTarget(names.wait, targetNamesOf(names)))
}

private fun targetNamesOf(names: TargetWaitNames): List<String> =
    (listOf(names.targets) + names.otherTargets).flatMap { targets ->
        listOf(targets.selector.text, targets.selector.tag, targets.mark)
    }
