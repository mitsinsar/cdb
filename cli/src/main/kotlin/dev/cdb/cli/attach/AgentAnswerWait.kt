package dev.cdb.cli.attach

import dev.cdb.cli.launch.READINESS_POLL_MS
import dev.cdb.client.connection.ClientResult
import dev.cdb.client.connection.REQUEST_TIMEOUT_MS
import dev.cdb.client.discovery.AppDirectory
import dev.cdb.client.discovery.RunningApps
import dev.cdb.client.discovery.readRunningApps
import dev.cdb.protocol.discovery.PortFile
import dev.cdb.protocol.response.AgentError
import dev.cdb.protocol.response.Response

internal sealed interface AgentAnswer {
    data class Answered(
        val portFile: PortFile,
    ) : AgentAnswer

    data class Errored(
        val error: AgentError.Internal,
    ) : AgentAnswer

    data class AppsUnreadable(
        val running: RunningApps.Unreadable,
    ) : AgentAnswer

    data object TimedOut : AgentAnswer
}

internal class AgentAnswerWait(
    private val directory: AppDirectory,
    private val tools: AttachTools,
) {
    fun await(
        pid: Long,
        deadlineMs: Long,
    ): AgentAnswer {
        while (true) {
            val answer = tryOnce(pid, deadlineMs)
            if (answer != null) return answer
            if (tools.environment.clock() >= deadlineMs) return AgentAnswer.TimedOut
            tools.environment.pause(READINESS_POLL_MS)
        }
    }

    private fun tryOnce(
        pid: Long,
        deadlineMs: Long,
    ): AgentAnswer? {
        val remainingMs = deadlineMs - tools.environment.clock()
        if (remainingMs <= 0) return null
        return when (val running = readRunningApps(directory)) {
            is RunningApps.Unreadable -> AgentAnswer.AppsUnreadable(running)
            is RunningApps.Listed -> askAgent(running.apps, pid, remainingMs)
        }
    }

    private fun askAgent(
        apps: List<PortFile>,
        pid: Long,
        remainingMs: Long,
    ): AgentAnswer? {
        val portFile = apps.firstOrNull { app -> app.pid == pid } ?: return null
        val result = tools.askInfo(portFile, minOf(remainingMs, REQUEST_TIMEOUT_MS))
        if (result !is ClientResult.Answered) return null
        return answerOf(portFile, result.outcome)
    }
}

private fun answerOf(
    portFile: PortFile,
    outcome: Response.Outcome,
): AgentAnswer {
    if (outcome !is Response.Outcome.Failure) return AgentAnswer.Answered(portFile)
    val error = outcome.error
    if (error is AgentError.Internal) return AgentAnswer.Errored(error)
    return AgentAnswer.Answered(portFile)
}
