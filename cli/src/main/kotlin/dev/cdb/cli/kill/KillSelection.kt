package dev.cdb.cli.kill

import dev.cdb.cli.CommandFailure
import dev.cdb.cli.selection.AppSelection
import dev.cdb.cli.selection.noAppRunning
import dev.cdb.cli.selection.noMatchingApp
import dev.cdb.cli.selection.selectApp
import dev.cdb.cli.selection.severalAppsRunning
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
        AppSelection.NoneRunning -> KillSelection.Failed(noAppRunning(cdbHome))
        is AppSelection.NoMatch -> KillSelection.Failed(noMatchingApp(selection))
        is AppSelection.SeveralRunning -> KillSelection.Failed(severalAppsRunning(selection))
    }
