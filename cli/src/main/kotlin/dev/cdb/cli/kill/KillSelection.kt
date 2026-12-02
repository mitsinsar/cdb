package dev.cdb.cli.kill

import dev.cdb.cli.CommandFailure
import dev.cdb.cli.selection.noAppRunning
import dev.cdb.cli.selection.selectionFailure
import dev.cdb.client.selection.AppSelection
import dev.cdb.client.selection.selectApp
import dev.cdb.protocol.discovery.PortFile
import java.nio.file.Path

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
    cdbHome: Path,
): KillSelection {
    if (running.isEmpty()) return KillSelection.Failed(noAppRunning(cdbHome))
    if (query.isAll) return KillSelection.Selected(running)
    return selectionOf(selectApp(running, query.app), cdbHome)
}

private fun selectionOf(
    selection: AppSelection,
    cdbHome: Path,
): KillSelection =
    when (selection) {
        is AppSelection.Selected -> KillSelection.Selected(listOf(selection.app))
        is AppSelection.NotSelected -> KillSelection.Failed(selectionFailure(selection, cdbHome))
    }
