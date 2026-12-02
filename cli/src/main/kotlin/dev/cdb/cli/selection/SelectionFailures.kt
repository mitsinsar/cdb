package dev.cdb.cli.selection

import dev.cdb.cli.CliText
import dev.cdb.cli.CommandFailure
import dev.cdb.cli.ExitCode
import dev.cdb.client.discovery.DiscoveryText
import dev.cdb.client.discovery.RunningApps
import dev.cdb.client.selection.AppSelection
import dev.cdb.protocol.discovery.PortFile
import java.nio.file.Path

internal fun noAppRunning(cdbHome: Path): CommandFailure =
    CommandFailure(ExitCode.NO_APP, DiscoveryText.noAppRunning(cdbHome))

internal fun appsUnreadable(running: RunningApps.Unreadable): CommandFailure =
    CommandFailure(ExitCode.NO_APP, running.message)

internal fun selectionFailure(
    selection: AppSelection.NotSelected,
    cdbHome: Path,
): CommandFailure =
    when (selection) {
        AppSelection.NoneRunning -> noAppRunning(cdbHome)
        is AppSelection.NoMatch -> noMatchingApp(selection)
        is AppSelection.SeveralRunning -> severalAppsRunning(selection)
    }

private fun noMatchingApp(selection: AppSelection.NoMatch): CommandFailure =
    CommandFailure(ExitCode.NO_APP, CliText.noMatchingApp(selection.query, labelsOf(selection.running)))

private fun severalAppsRunning(selection: AppSelection.SeveralRunning): CommandFailure =
    CommandFailure(ExitCode.NO_APP, CliText.severalAppsRunning(labelsOf(selection.running)))

private fun labelsOf(apps: List<PortFile>): List<String> = apps.map { app -> CliText.appLabel(app.name, app.pid) }
