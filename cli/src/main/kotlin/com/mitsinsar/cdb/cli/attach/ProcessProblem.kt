package com.mitsinsar.cdb.cli.attach

import com.mitsinsar.cdb.cli.ExitCode

private const val DOMAIN_SEPARATOR = '\\'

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
    if (processUser == null || ownUser.isEmpty() || accountNameOf(processUser) == accountNameOf(ownUser)) return null
    return failedWith(ExitCode.NO_APP, AttachTargetText.anotherUser(target.label, processUser, ownUser))
}

// Windows names a process's user COMPUTER\name or DOMAIN\name, while the user.name property holds the name alone.
private fun accountNameOf(user: String): String = user.substringAfterLast(DOMAIN_SEPARATOR)
