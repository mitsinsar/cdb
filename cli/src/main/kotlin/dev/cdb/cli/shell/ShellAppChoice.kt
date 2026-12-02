package dev.cdb.cli.shell

import dev.cdb.cli.CommandFailure
import dev.cdb.cli.selection.appsUnreadable
import dev.cdb.cli.selection.selectionFailure
import dev.cdb.client.discovery.RunningApps
import dev.cdb.client.selection.AppSelection
import dev.cdb.client.selection.selectApp
import java.nio.file.Path

internal sealed interface ShellAppChoice {
    data class Chosen(
        val query: String,
        val isRunning: Boolean,
    ) : ShellAppChoice

    data class Failed(
        val failure: CommandFailure,
    ) : ShellAppChoice
}

internal fun chooseShellApp(
    running: RunningApps,
    query: String?,
    cdbHome: Path,
): ShellAppChoice {
    if (query != null) return ShellAppChoice.Chosen(query, isRunning = isMatching(running, query))
    return when (running) {
        is RunningApps.Unreadable -> ShellAppChoice.Failed(appsUnreadable(running))
        is RunningApps.Listed -> onlyRunningApp(running, cdbHome)
    }
}

private fun isMatching(
    running: RunningApps,
    query: String,
): Boolean {
    if (running !is RunningApps.Listed) return false
    return when (selectApp(running.apps, query)) {
        is AppSelection.Selected, is AppSelection.SeveralRunning -> true
        AppSelection.NoneRunning, is AppSelection.NoMatch -> false
    }
}

private fun onlyRunningApp(
    running: RunningApps.Listed,
    cdbHome: Path,
): ShellAppChoice =
    when (val selection = selectApp(running.apps, query = null)) {
        is AppSelection.Selected -> ShellAppChoice.Chosen(selection.app.name, isRunning = true)
        is AppSelection.NotSelected -> ShellAppChoice.Failed(selectionFailure(selection, cdbHome))
    }
