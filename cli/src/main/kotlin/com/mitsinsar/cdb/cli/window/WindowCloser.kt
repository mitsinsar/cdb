package com.mitsinsar.cdb.cli.window

import com.mitsinsar.cdb.cli.CommandRunner
import com.mitsinsar.cdb.cli.RunOutcome
import com.mitsinsar.cdb.cli.dialog.FileDialogNames
import com.mitsinsar.cdb.cli.unexpectedResult
import com.mitsinsar.cdb.protocol.discovery.PortFile
import com.mitsinsar.cdb.protocol.request.Command
import com.mitsinsar.cdb.protocol.request.WindowChange
import com.mitsinsar.cdb.protocol.request.WindowSelector
import com.mitsinsar.cdb.protocol.response.CommandResult

internal data class WindowCloseTools(
    val runner: CommandRunner,
    val awaitExit: (Long, Long) -> Boolean,
    val isPortFilePresent: (PortFile) -> Boolean,
    val removeStale: (PortFile) -> Unit,
    val reportWaiting: (PortFile) -> Unit,
    val dialogNames: FileDialogNames,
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
        return when (val outcome = tools.runner.runIfSupported(appQuery, command, tools.reportWaiting)) {
            is RunOutcome.Succeeded -> answered(outcome, timeoutMs)
            is RunOutcome.Failed -> unanswered(outcome, command, timeoutMs)
        }
    }

    private fun answered(
        outcome: RunOutcome.Succeeded,
        timeoutMs: Long,
    ): WindowCloseOutcome {
        val refused = outcome.result as? CommandResult.WindowRefused
        if (refused != null) return refusedClose(refused, outcome.app, timeoutMs)
        val closed = outcome.result as? CommandResult.WindowClosed
        if (closed == null) return WindowCloseOutcome.Refused(unexpectedResult(outcome.app))
        if (!closed.isClosed) return WindowCloseOutcome.StillOpen(outcome.app, closed.window, timeoutMs)
        return WindowCloseOutcome.Closed(outcome.app, closed.window, hasAppExited = false)
    }

    private fun refusedClose(
        refused: CommandResult.WindowRefused,
        app: PortFile,
        timeoutMs: Long,
    ): WindowCloseOutcome =
        WindowCloseOutcome.Refused(
            refusedFailure(refused, WindowChange.Close(timeoutMs), RefusedApp(app, tools.dialogNames)),
        )

    private fun unanswered(
        outcome: RunOutcome.Failed,
        command: Command,
        timeoutMs: Long,
    ): WindowCloseOutcome {
        val lost = outcome.lostAnswer?.takeIf { lostAnswer -> lostAnswer.command == command }
        if (lost == null) return WindowCloseOutcome.Refused(outcome.failure)
        val hasExited = tools.awaitExit(lost.app.pid, timeoutMs)
        // The agent's shutdown hook removes the port file, so a process without one is already exiting.
        val isPortFileLeft = tools.isPortFilePresent(lost.app)
        if (!hasExited && isPortFileLeft) return WindowCloseOutcome.Refused(outcome.failure)
        if (isPortFileLeft) tools.removeStale(lost.app)
        return WindowCloseOutcome.Closed(lost.app, window = null, hasAppExited = true)
    }
}
