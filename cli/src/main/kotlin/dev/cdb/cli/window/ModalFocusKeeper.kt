package dev.cdb.cli.window

import dev.cdb.cli.CommandRunner
import dev.cdb.cli.RunOutcome
import dev.cdb.protocol.discovery.PortFile
import dev.cdb.protocol.request.Command
import dev.cdb.protocol.request.WindowChange
import dev.cdb.protocol.response.CommandResult
import dev.cdb.protocol.window.WindowInfo
import dev.cdb.protocol.window.WindowState

internal fun withModalCause(
    outcome: WindowChangeOutcome,
    change: WindowChange,
    listWindows: (PortFile) -> List<WindowInfo>,
): WindowChangeOutcome {
    if (change != WindowChange.Focus || outcome !is WindowChangeOutcome.NotAsAsked) return outcome
    val dialog = modalDialogKeepingFocus(outcome.window, listWindows(outcome.app)) ?: return outcome
    val subject = windowSubject(outcome.window, outcome.app)
    return outcome.copy(message = WindowFailureText.keptByModal(subject, windowName(dialog), outcome.app.pid))
}

internal fun showingWindowsOf(
    runner: CommandRunner,
    app: PortFile,
): List<WindowInfo> {
    val outcome = runner.runIfSupported(app.pid.toString(), Command.ListWindows)
    val listed = (outcome as? RunOutcome.Succeeded)?.result as? CommandResult.WindowList
    return listed?.windows.orEmpty()
}

private fun modalDialogKeepingFocus(
    target: WindowInfo,
    windows: List<WindowInfo>,
): WindowInfo? = windows.firstOrNull { window -> window.index != target.index && WindowState.MODAL in window.states }
