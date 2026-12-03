package com.mitsinsar.cdb.cli.attach

import com.mitsinsar.cdb.cli.ExitCode
import com.mitsinsar.cdb.cli.devices.ProbeResult
import com.mitsinsar.cdb.cli.devices.probeResultOf
import com.mitsinsar.cdb.cli.launch.deadlineAfter
import com.mitsinsar.cdb.cli.selection.appsUnreadable
import com.mitsinsar.cdb.client.connection.REQUEST_TIMEOUT_MS
import com.mitsinsar.cdb.client.discovery.AppDirectory
import com.mitsinsar.cdb.client.discovery.RunningApps
import com.mitsinsar.cdb.client.discovery.readRunningApps
import com.mitsinsar.cdb.protocol.discovery.PortFile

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
            is TargetSearch.Unlisted -> refusalOfUnlisted(search.target, search.attachableLabels, tools)
            is TargetSearch.Missing -> AttachResult.Failed(search.failure)
        }

    private fun attachTo(run: AttachRun): AttachResult {
        existingAgentResult(run)?.let { result -> return result }
        processProblemOf(run.target, tools)?.let { problem -> return problem }
        reportTarget(run.target.label)
        return AgentLoading(directory, tools).loadAndConfirm(run)
    }

    private fun existingAgentResult(run: AttachRun): AttachResult? {
        val existing = run.target.existingAgent ?: return null
        val answer = tools.askInfo(existing, probeTimeoutMs(run.deadlineMs))
        return when (val probe = probeResultOf(existing, answer)) {
            is ProbeResult.Alive -> AttachResult.AlreadyAttached(existing)
            is ProbeResult.Unresponsive -> silentAgent(run.target, probe.reason)
            is ProbeResult.Stale -> removeStaleAgent(probe.portFile, run.target)
        }
    }

    private fun silentAgent(
        target: AttachTarget,
        reason: String,
    ): AttachResult.Failed = failedWith(ExitCode.NO_APP, AttachOutcomeText.existingAgentSilent(target.label, reason))

    // A crashed app's pid may since belong to a process that is not a JVM.
    private fun removeStaleAgent(
        portFile: PortFile,
        target: AttachTarget,
    ): AttachResult? {
        directory.removeStale(portFile)
        return refusalUnlessListed(target, tools)
    }

    private fun deadlineFor(spec: AttachSpec): Long = deadlineAfter(tools.environment.clock(), spec.timeoutMs)

    private fun probeTimeoutMs(deadlineMs: Long): Long =
        minOf(deadlineMs - tools.environment.clock(), REQUEST_TIMEOUT_MS).coerceAtLeast(1)
}
