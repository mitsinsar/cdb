package dev.cdb.cli.window

import dev.cdb.cli.CommandDraft
import dev.cdb.cli.CommandRunner
import dev.cdb.cli.DraftOutcome
import dev.cdb.cli.RunOutcome
import dev.cdb.cli.unexpectedResult
import dev.cdb.protocol.discovery.PortFile
import dev.cdb.protocol.request.Command
import dev.cdb.protocol.request.WindowChange
import dev.cdb.protocol.request.WindowSelector
import dev.cdb.protocol.response.CommandResult

internal data class WindowCloseTools(
    val runner: CommandRunner,
    val awaitExit: (Long, Long) -> Boolean,
    val isPortFilePresent: (PortFile) -> Boolean,
    val removeStale: (PortFile) -> Unit,
    val reportWaiting: (PortFile) -> Unit,
)

internal class WindowCloser(
    private val tools: WindowCloseTools,
) {
    fun close(
        appQuery: String?,
        window: WindowSelector?,
        timeoutMs: Long,
    ): WindowCloseOutcome {
        val command = Command.ChangeWindow(window, WindowChange.Close(timeoutMs))
        return when (val outcome = tools.runner.runIfSupported(appQuery, waitReportingDraft(command))) {
            is RunOutcome.Succeeded -> answered(outcome, timeoutMs)
            is RunOutcome.Failed -> unanswered(outcome, command, timeoutMs)
        }
    }

    private fun answered(
        outcome: RunOutcome.Succeeded,
        timeoutMs: Long,
    ): WindowCloseOutcome {
        val closed = outcome.result as? CommandResult.WindowClosed
        if (closed == null) return WindowCloseOutcome.Refused(unexpectedResult(outcome.app))
        if (!closed.isClosed) return WindowCloseOutcome.StillOpen(outcome.app, closed.window, timeoutMs)
        return WindowCloseOutcome.Closed(outcome.app, closed.window, hasAppExited = false)
    }

    private fun unanswered(
        outcome: RunOutcome.Failed,
        command: Command,
        timeoutMs: Long,
    ): WindowCloseOutcome {
        val lost = outcome.lostAnswer?.takeIf { lostAnswer -> lostAnswer.command == command }
        if (lost == null) return WindowCloseOutcome.Refused(outcome.failure)
        val hasExited = tools.awaitExit(lost.app.pid, timeoutMs)
        if (!hasExited) return WindowCloseOutcome.Refused(outcome.failure)
        if (tools.isPortFilePresent(lost.app)) tools.removeStale(lost.app)
        return WindowCloseOutcome.Closed(lost.app, window = null, hasAppExited = true)
    }

    private fun waitReportingDraft(command: Command): CommandDraft =
        CommandDraft { marks ->
            tools.reportWaiting(marks.app)
            DraftOutcome.Ready(command)
        }
}
