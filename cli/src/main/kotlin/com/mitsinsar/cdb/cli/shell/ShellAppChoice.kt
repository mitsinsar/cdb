package com.mitsinsar.cdb.cli.shell

import com.mitsinsar.cdb.cli.CommandFailure
import com.mitsinsar.cdb.cli.selection.NoAppContext
import com.mitsinsar.cdb.cli.selection.appsUnreadable
import com.mitsinsar.cdb.cli.selection.selectionFailure
import com.mitsinsar.cdb.client.discovery.RunningApps
import com.mitsinsar.cdb.client.selection.AppSelection
import com.mitsinsar.cdb.client.selection.selectApp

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
    noAppContextIn: (RunningApps.Listed) -> NoAppContext,
): ShellAppChoice {
    if (query != null) return ShellAppChoice.Chosen(query, isRunning = isMatching(running, query))
    return when (running) {
        is RunningApps.Unreadable -> ShellAppChoice.Failed(appsUnreadable(running))
        is RunningApps.Listed -> onlyRunningApp(running, noAppContextIn(running))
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
    noAppContext: NoAppContext,
): ShellAppChoice =
    when (val selection = selectApp(running.apps, query = null)) {
        is AppSelection.Selected -> ShellAppChoice.Chosen(selection.app.name, isRunning = true)
        is AppSelection.NotSelected -> ShellAppChoice.Failed(selectionFailure(selection, noAppContext))
    }
