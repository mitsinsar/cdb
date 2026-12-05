package com.mitsinsar.cdb.cli.quit

import com.mitsinsar.cdb.cli.RunOutcome
import com.mitsinsar.cdb.protocol.discovery.PortFile
import com.mitsinsar.cdb.protocol.request.Command
import com.mitsinsar.cdb.protocol.response.CommandResult

internal enum class QuitWatchEnd { EXITED, KEPT_RUNNING, TIMED_OUT }

internal class QuitWatcher(
    private val tools: QuitTools,
) {
    fun watch(
        app: PortFile,
        timeoutMs: Long,
    ): QuitWatchEnd {
        val deadlineMs = tools.clock() + timeoutMs
        var state: QuitWatchState = QuitWatchState.Waiting(emptySinceMs = null)
        while (state is QuitWatchState.Waiting) {
            val waitMs = minOf(QUIT_POLL_MS, deadlineMs - tools.clock())
            if (waitMs <= 0) return QuitWatchEnd.TIMED_OUT
            state = nextQuitState(state, sampleOf(app, waitMs, deadlineMs), tools.clock())
        }
        return if (state is QuitWatchState.Exited) QuitWatchEnd.EXITED else QuitWatchEnd.KEPT_RUNNING
    }

    private fun sampleOf(
        app: PortFile,
        waitMs: Long,
        deadlineMs: Long,
    ): QuitSample {
        if (tools.awaitExit(app.pid, waitMs)) return QuitSample.Exited
        val readTimeoutMs = minOf(deadlineMs - tools.clock(), POLL_READ_TIMEOUT_MS)
        if (readTimeoutMs <= 0) return QuitSample.AgentGone
        return windowsSampleOf(app, readTimeoutMs)
    }

    private fun windowsSampleOf(
        app: PortFile,
        readTimeoutMs: Long,
    ): QuitSample {
        val outcome = tools.runner.runIfSupportedWithin(app, Command.ListWindows, readTimeoutMs)
        if (outcome !is RunOutcome.Succeeded) return QuitSample.AgentGone
        val list = outcome.result as? CommandResult.WindowList ?: return QuitSample.AgentGone
        return QuitSample.Windows(list.windows.size)
    }
}
