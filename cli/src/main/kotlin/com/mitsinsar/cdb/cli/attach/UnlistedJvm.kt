package com.mitsinsar.cdb.cli.attach

import com.mitsinsar.cdb.cli.ExitCode

// The JDK's attach signals the process with SIGQUIT, which ends most processes that are not JVMs.
internal fun refusalOfUnlisted(
    target: AttachTarget,
    attachableLabels: List<String>,
    tools: AttachTools,
): AttachResult.Failed =
    processProblemOf(target, tools)
        ?: failedWith(ExitCode.NO_APP, AttachTargetText.notJvm(target.pid, attachableLabels))

internal fun refusalUnlessListed(
    target: AttachTarget,
    tools: AttachTools,
): AttachResult.Failed? =
    when (val listing = tools.jvmAttach.listJvms()) {
        is JvmListing.Listed -> refusalUnlessChosen(target, listing.jvms, tools)
        JvmListing.AttachUnavailable -> AttachResult.Failed(noJdkAttachFailure())
    }

private fun refusalUnlessChosen(
    target: AttachTarget,
    jvms: List<AttachableJvm>,
    tools: AttachTools,
): AttachResult.Failed? {
    val choice = chooseJvm(jvms, target.pid.toString(), tools.environment.ownPid)
    val unlisted = choice as? JvmChoice.Unlisted ?: return null
    return refusalOfUnlisted(target, jvmLabelsOf(unlisted.attachable), tools)
}
