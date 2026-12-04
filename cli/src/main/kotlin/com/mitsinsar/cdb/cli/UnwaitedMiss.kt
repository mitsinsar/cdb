package com.mitsinsar.cdb.cli

import com.mitsinsar.cdb.protocol.request.FEATURE_TARGET_WAIT
import com.mitsinsar.cdb.protocol.request.NO_TARGET_WAIT_MS
import com.mitsinsar.cdb.protocol.response.CommandResult

internal fun outcomeAfterWaitCheck(
    outcome: RunOutcome,
    readInfo: () -> RunOutcome,
    flagNames: FlagNames,
): RunOutcome {
    val refusal = (outcome as? RunOutcome.Failed)?.refusal ?: return outcome
    if (waitedMsOf(refusal) == NO_TARGET_WAIT_MS) return outcome
    if (!lacksTargetWait(readInfo())) return outcome
    return unwaitedMiss(refusal, flagNames)
}

private fun lacksTargetWait(info: RunOutcome): Boolean {
    val agentInfo = (info as? RunOutcome.Succeeded)?.result as? CommandResult.InfoResult ?: return false
    return FEATURE_TARGET_WAIT !in agentInfo.features
}

private fun unwaitedMiss(
    refusal: AgentRefusal,
    flagNames: FlagNames,
): RunOutcome {
    val unwaited = refusal.copy(command = withoutTargetWait(refusal.command))
    val miss = agentFailure(unwaited, unwaited.command, flagNames)
    val note = TargetWaitText.agentCannotWait(labelOf(refusal.app))
    return RunOutcome.Failed(miss.copy(message = "${miss.message}\n$note"), unwaited)
}
