package dev.cdb.cli.attach

import dev.cdb.cli.ExitCode
import dev.cdb.cli.devices.ProbeResult
import dev.cdb.cli.devices.probeResultOf
import dev.cdb.cli.launch.deadlineAfter
import dev.cdb.cli.selection.appsUnreadable
import dev.cdb.client.connection.REQUEST_TIMEOUT_MS
import dev.cdb.client.discovery.AppDirectory
import dev.cdb.client.discovery.RunningApps
import dev.cdb.client.discovery.readRunningApps
import dev.cdb.protocol.discovery.PortFile

internal class Attacher(
    private val directory: AppDirectory,
    private val tools: AttachTools,
    private val reportTarget: (String) -> Unit,
) {
    fun attach(spec: AttachSpec): AttachResult =
        when (val running = readRunningApps(directory)) {
            is RunningApps.Listed -> attachToFound(TargetFinder(tools).find(spec.query, running.apps), spec)
            is RunningApps.Unreadable -> AttachResult.Failed(appsUnreadable(running))
        }

    // Listing the JVMs reads every JVM's performance data and takes seconds on a busy machine; --timeout covers
    // only the attach and the agent's answer, so the deadline starts once the target is found.
    private fun attachToFound(
        search: TargetSearch,
        spec: AttachSpec,
    ): AttachResult =
        when (search) {
            is TargetSearch.Found -> attachTo(AttachRun(search.target, spec, deadlineFor(spec)))
            is TargetSearch.Missing -> AttachResult.Failed(search.failure)
        }

    private fun attachTo(run: AttachRun): AttachResult {
        existingAgentResult(run)?.let { result -> return result }
        processProblem(run.target)?.let { problem -> return problem }
        reportTarget(run.target.label)
        return AgentLoading(directory, tools).loadAndConfirm(run)
    }

    private fun existingAgentResult(run: AttachRun): AttachResult? {
        val existing = run.target.existingAgent ?: return null
        val answer = tools.askInfo(existing, probeTimeoutMs(run.deadlineMs))
        return when (val probe = probeResultOf(existing, answer)) {
            is ProbeResult.Alive -> AttachResult.AlreadyAttached(existing)
            is ProbeResult.Unresponsive -> silentAgent(run.target, probe.reason)
            is ProbeResult.Stale -> removeStaleAgent(probe.portFile)
        }
    }

    private fun silentAgent(
        target: AttachTarget,
        reason: String,
    ): AttachResult.Failed = failedWith(ExitCode.NO_APP, AttachOutcomeText.existingAgentSilent(target.label, reason))

    private fun removeStaleAgent(portFile: PortFile): AttachResult? {
        directory.removeStale(portFile)
        return null
    }

    private fun processProblem(target: AttachTarget): AttachResult.Failed? =
        when (val lookup = tools.lookUpProcess(target.pid)) {
            ProcessLookup.NotRunning -> failedWith(ExitCode.NO_APP, AttachTargetText.noSuchPid(target.pid))
            is ProcessLookup.Running -> otherUserProblem(target, lookup.user)
        }

    private fun otherUserProblem(
        target: AttachTarget,
        processUser: String?,
    ): AttachResult.Failed? {
        val ownUser = tools.environment.user
        if (processUser == null || ownUser.isEmpty() || processUser == ownUser) return null
        return failedWith(ExitCode.NO_APP, AttachTargetText.anotherUser(target.label, processUser, ownUser))
    }

    private fun deadlineFor(spec: AttachSpec): Long = deadlineAfter(tools.environment.clock(), spec.timeoutMs)

    private fun probeTimeoutMs(deadlineMs: Long): Long =
        minOf(deadlineMs - tools.environment.clock(), REQUEST_TIMEOUT_MS).coerceAtLeast(1)
}
