package com.mitsinsar.cdb.cli.launch.bundle

import com.mitsinsar.cdb.cli.CommandFailure
import java.nio.file.Path

internal data class AgentRequest(
    val agentJar: Path,
    val options: String,
    val appName: String,
)

internal sealed interface JvmPids {
    data class Listed(
        val pids: Set<Long>,
    ) : JvmPids

    data class Unavailable(
        val failure: CommandFailure,
    ) : JvmPids
}

internal sealed interface AgentLoadAttempt {
    data object Loaded : AgentLoadAttempt

    data object NoInstrument : AgentLoadAttempt

    data class NotReady(
        val failure: CommandFailure,
    ) : AgentLoadAttempt

    data class Failed(
        val failure: CommandFailure,
    ) : AgentLoadAttempt
}

internal interface LaunchedJvmAttach {
    fun listJvmPids(): JvmPids

    fun loadAgent(
        pid: Long,
        request: AgentRequest,
        timeoutMs: Long,
    ): AgentLoadAttempt
}
