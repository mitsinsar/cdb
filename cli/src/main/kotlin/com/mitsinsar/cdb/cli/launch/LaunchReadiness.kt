package com.mitsinsar.cdb.cli.launch

import com.mitsinsar.cdb.protocol.discovery.PortFile
import com.mitsinsar.cdb.protocol.response.CommandResult

private const val CLEAN_EXIT_CODE = 0

internal enum class Until { AGENT, WINDOW }

internal enum class LaunchStage { PROCESS_STARTED, AGENT_UP, UI_STARTED, WINDOW_SHOWN }

internal data class LaunchedJvm(
    val portFile: PortFile,
    val info: CommandResult.InfoResult?,
)

internal data class ReadinessObservation(
    val exitCode: Int?,
    val jvms: List<LaunchedJvm>,
)

internal sealed interface ReadinessState {
    sealed interface Settled : ReadinessState

    data class Ready(
        val portFile: PortFile,
        val others: List<PortFile>,
    ) : Settled

    data class WaitingFor(
        val stage: LaunchStage,
    ) : ReadinessState

    data class FailedEarly(
        val exitCode: Int,
    ) : Settled

    data class TimedOut(
        val stageReached: LaunchStage,
        val hasExitedCleanly: Boolean,
    ) : Settled
}

internal class LaunchReadiness(
    val until: Until,
    timeoutMs: Long,
    private val clock: () -> Long,
) {
    private val deadlineMs = deadlineAfter(clock(), timeoutMs)

    fun check(observation: ReadinessObservation): ReadinessState {
        val ready = observation.jvms.firstOrNull(::isReady)
        if (ready != null) return readyState(ready, observation.jvms)
        val exitCode = observation.exitCode
        if (exitCode != null && exitCode != CLEAN_EXIT_CODE) return ReadinessState.FailedEarly(exitCode)
        val stageReached = stageReached(observation.jvms)
        if (clock() >= deadlineMs) return ReadinessState.TimedOut(stageReached, exitCode == CLEAN_EXIT_CODE)
        return ReadinessState.WaitingFor(nextStage(stageReached))
    }

    fun remainingMs(): Long = (deadlineMs - clock()).coerceAtLeast(0)

    private fun isReady(jvm: LaunchedJvm): Boolean =
        when (until) {
            Until.AGENT -> true
            Until.WINDOW -> hasWindow(jvm.info)
        }

    private fun nextStage(stageReached: LaunchStage): LaunchStage =
        when (until) {
            Until.AGENT -> LaunchStage.AGENT_UP
            Until.WINDOW -> LaunchStage.entries[stageReached.ordinal + 1]
        }
}

private fun readyState(
    ready: LaunchedJvm,
    jvms: List<LaunchedJvm>,
): ReadinessState.Ready {
    val others = jvms.map(LaunchedJvm::portFile).filter { portFile -> portFile != ready.portFile }
    return ReadinessState.Ready(ready.portFile, others)
}

private fun stageReached(jvms: List<LaunchedJvm>): LaunchStage {
    if (jvms.isEmpty()) return LaunchStage.PROCESS_STARTED
    if (jvms.any { jvm -> jvm.info?.isUiStarted == true }) return LaunchStage.UI_STARTED
    return LaunchStage.AGENT_UP
}

private fun hasWindow(info: CommandResult.InfoResult?): Boolean =
    info != null && info.isUiStarted && info.windowCount > 0

internal fun deadlineAfter(
    startMs: Long,
    timeoutMs: Long,
): Long {
    if (timeoutMs > Long.MAX_VALUE - startMs) return Long.MAX_VALUE
    return startMs + timeoutMs
}
