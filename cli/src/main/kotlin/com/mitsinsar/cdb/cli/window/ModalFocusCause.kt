package com.mitsinsar.cdb.cli.window

import com.mitsinsar.cdb.cli.CommandRunner
import com.mitsinsar.cdb.cli.RunOutcome
import com.mitsinsar.cdb.protocol.discovery.PortFile
import com.mitsinsar.cdb.protocol.request.Command
import com.mitsinsar.cdb.protocol.request.WindowChange
import com.mitsinsar.cdb.protocol.response.CommandResult
import com.mitsinsar.cdb.protocol.window.WindowInfo
import com.mitsinsar.cdb.protocol.window.WindowState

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
    val outcome = runner.runIfSupportedOn(app, Command.ListWindows)
    val listed = (outcome as? RunOutcome.Succeeded)?.result as? CommandResult.WindowList
    return listed?.windows.orEmpty()
}

private fun modalDialogKeepingFocus(
    target: WindowInfo,
    windows: List<WindowInfo>,
): WindowInfo? = windows.firstOrNull { window -> window.index != target.index && WindowState.MODAL in window.states }
