package com.mitsinsar.cdb.cli.attach

import com.mitsinsar.cdb.cli.ExitCode

internal fun processProblemOf(
    target: AttachTarget,
    tools: AttachTools,
): AttachResult.Failed? =
    when (val lookup = tools.lookUpProcess(target.pid)) {
        ProcessLookup.NotRunning -> failedWith(ExitCode.NO_APP, AttachTargetText.noSuchPid(target.pid))
        is ProcessLookup.Running -> otherUserProblem(target, lookup.user, tools.environment.user)
    }

private fun otherUserProblem(
    target: AttachTarget,
    processUser: String?,
    ownUser: String,
): AttachResult.Failed? {
    if (processUser == null || ownUser.isEmpty() || processUser == ownUser) return null
    return failedWith(ExitCode.NO_APP, AttachTargetText.anotherUser(target.label, processUser, ownUser))
}
