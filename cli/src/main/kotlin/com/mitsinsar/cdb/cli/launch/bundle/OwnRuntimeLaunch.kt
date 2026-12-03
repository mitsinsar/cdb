package com.mitsinsar.cdb.cli.launch.bundle

import com.mitsinsar.cdb.cli.CommandFailure
import com.mitsinsar.cdb.cli.ExitCode

private const val JVM_POLL_MS = 100L

internal sealed interface OwnRuntimeLoad {
    data class Loaded(
        val pid: Long,
    ) : OwnRuntimeLoad

    data class LauncherExited(
        val exitCode: Int,
    ) : OwnRuntimeLoad

    data object NoJvmInTime : OwnRuntimeLoad

    data class Failed(
        val failure: CommandFailure,
    ) : OwnRuntimeLoad
}

private sealed interface JvmSearch {
    data class Found(
        val pid: Long,
    ) : JvmSearch

    data class Ended(
        val load: OwnRuntimeLoad,
    ) : JvmSearch
}

internal class OwnRuntimeAgentLoader(
    private val attach: LaunchedJvmAttach,
    private val clock: () -> Long,
    private val pause: (Long) -> Unit,
) {
    fun load(
        launcher: Process,
        request: AgentRequest,
        deadlineMs: Long,
    ): OwnRuntimeLoad =
        when (val search = awaitJvm(launcher, deadlineMs)) {
            is JvmSearch.Found -> loadUntilReady(launcher, LoadTarget(search.pid, request, deadlineMs))
            is JvmSearch.Ended -> search.load
        }

    private fun awaitJvm(
        launcher: Process,
        deadlineMs: Long,
    ): JvmSearch {
        while (true) {
            if (!launcher.isAlive) return JvmSearch.Ended(OwnRuntimeLoad.LauncherExited(launcher.exitValue()))
            val search = searchOnce(launcher)
            if (search != null) return search
            if (clock() >= deadlineMs) return JvmSearch.Ended(OwnRuntimeLoad.NoJvmInTime)
            pause(JVM_POLL_MS)
        }
    }

    private fun searchOnce(launcher: Process): JvmSearch? =
        when (val listing = attach.listJvmPids()) {
            is JvmPids.Unavailable -> JvmSearch.Ended(OwnRuntimeLoad.Failed(listing.failure))
            is JvmPids.Listed -> launchedJvmIn(launcher, listing.pids)?.let(JvmSearch::Found)
        }

    private fun loadUntilReady(
        launcher: Process,
        target: LoadTarget,
    ): OwnRuntimeLoad {
        while (true) {
            val attempt = attach.loadAgent(target.pid, target.request, target.deadlineMs - clock())
            val notReady = attempt as? AgentLoadAttempt.NotReady ?: return settledLoadOf(attempt, target)
            if (!launcher.isAlive) return OwnRuntimeLoad.LauncherExited(launcher.exitValue())
            if (clock() >= target.deadlineMs) return OwnRuntimeLoad.Failed(notReady.failure)
            pause(JVM_POLL_MS)
        }
    }
}

private data class LoadTarget(
    val pid: Long,
    val request: AgentRequest,
    val deadlineMs: Long,
)

private fun launchedJvmIn(
    launcher: Process,
    jvmPids: Set<Long>,
): Long? {
    val launchedPids = listOf(launcher.pid()) + launcher.descendants().map(ProcessHandle::pid).toList()
    return launchedPids.firstOrNull { pid -> pid in jvmPids }
}

private fun settledLoadOf(
    attempt: AgentLoadAttempt,
    target: LoadTarget,
): OwnRuntimeLoad =
    when (attempt) {
        AgentLoadAttempt.Loaded -> OwnRuntimeLoad.Loaded(target.pid)
        AgentLoadAttempt.NoInstrument -> OwnRuntimeLoad.Failed(noInstrument(target.request.appName))
        is AgentLoadAttempt.NotReady -> OwnRuntimeLoad.Failed(attempt.failure)
        is AgentLoadAttempt.Failed -> OwnRuntimeLoad.Failed(attempt.failure)
    }

private fun noInstrument(appName: String): CommandFailure =
    CommandFailure(ExitCode.BAD_USAGE, OwnRuntimeText.noInstrument(appName, OWN_RUNTIME_FLAG))
