package com.mitsinsar.cdb.cli.attach

import com.mitsinsar.cdb.cli.CliText
import com.mitsinsar.cdb.cli.CommandFailure
import com.mitsinsar.cdb.cli.DurationText
import com.mitsinsar.cdb.cli.ExitCode
import com.mitsinsar.cdb.cli.launch.bundle.AgentLoadAttempt
import com.mitsinsar.cdb.cli.launch.bundle.AgentRequest
import com.mitsinsar.cdb.cli.launch.bundle.JvmPids
import com.mitsinsar.cdb.cli.launch.bundle.LaunchedJvmAttach

internal class LaunchAttach(
    private val jvmAttach: JvmAttach,
) : LaunchedJvmAttach {
    override fun listJvmPids(): JvmPids =
        when (val listing = jvmAttach.listJvms()) {
            is JvmListing.Listed -> JvmPids.Listed(listing.jvms.map(AttachableJvm::pid).toSet())
            JvmListing.AttachUnavailable -> JvmPids.Unavailable(noJdkAttachFailure())
        }

    override fun loadAgent(
        pid: Long,
        request: AgentRequest,
        timeoutMs: Long,
    ): AgentLoadAttempt {
        val problem = attachArgumentsProblem(request.agentJar.toString(), request.options)
        if (problem != null) return AgentLoadAttempt.Failed(CommandFailure(ExitCode.BAD_USAGE, problem))
        val load = AgentLoad(pid, request.agentJar, request.options, agentJarRelease(request.agentJar))
        val appLabel = CliText.appLabel(request.appName, pid)
        return when (val loaded = runWithin(timeoutMs) { jvmAttach.loadAgent(load) }) {
            is Bounded.Finished -> attemptOf(loaded.value, appLabel)
            Bounded.TimedOut -> notFinished(appLabel, timeoutMs)
        }
    }
}

private fun attemptOf(
    outcome: LoadOutcome,
    appLabel: String,
): AgentLoadAttempt {
    val refusal = (outcome as? LoadOutcome.Refused)?.refusal
    if (refusal == AttachRefusal.NoInstrument) return AgentLoadAttempt.NoInstrument
    val failure = loadFailureOf(outcome, appLabel) ?: return AgentLoadAttempt.Loaded
    if (refusal is AttachRefusal.NotReady) return AgentLoadAttempt.NotReady(failure)
    return AgentLoadAttempt.Failed(failure)
}

private fun notFinished(
    appLabel: String,
    timeoutMs: Long,
): AgentLoadAttempt.Failed {
    val message = AttachOutcomeText.attachNotFinished(appLabel, DurationText.of(timeoutMs))
    return AgentLoadAttempt.Failed(CommandFailure(ExitCode.NO_APP, message))
}
