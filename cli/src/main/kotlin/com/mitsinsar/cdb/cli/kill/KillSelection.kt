package com.mitsinsar.cdb.cli.kill

import com.mitsinsar.cdb.cli.CommandFailure
import com.mitsinsar.cdb.cli.selection.NoAppContext
import com.mitsinsar.cdb.cli.selection.noAppRunning
import com.mitsinsar.cdb.cli.selection.selectionFailure
import com.mitsinsar.cdb.client.selection.AppSelection
import com.mitsinsar.cdb.client.selection.selectApp
import com.mitsinsar.cdb.protocol.discovery.PortFile

internal data class KillQuery(
    val app: String?,
    val isAll: Boolean,
)

internal sealed interface KillSelection {
    data class Selected(
        val apps: List<PortFile>,
    ) : KillSelection

    data class Failed(
        val failure: CommandFailure,
    ) : KillSelection
}

internal fun selectAppsToKill(
    running: List<PortFile>,
    query: KillQuery,
    noAppContext: NoAppContext,
): KillSelection {
    if (running.isEmpty()) return KillSelection.Failed(noAppRunning(noAppContext))
    if (query.isAll) return KillSelection.Selected(running)
    return selectionOf(selectApp(running, query.app), noAppContext)
}

private fun selectionOf(
    selection: AppSelection,
    noAppContext: NoAppContext,
): KillSelection =
    when (selection) {
        is AppSelection.Selected -> KillSelection.Selected(listOf(selection.app))
        is AppSelection.NotSelected -> KillSelection.Failed(selectionFailure(selection, noAppContext))
    }
