package com.mitsinsar.cdb.cli.selection

import com.mitsinsar.cdb.cli.CliText
import com.mitsinsar.cdb.cli.CommandFailure
import com.mitsinsar.cdb.cli.ExitCode
import com.mitsinsar.cdb.client.discovery.DiscoveryText
import com.mitsinsar.cdb.client.discovery.RunningApps
import com.mitsinsar.cdb.client.selection.AppSelection
import com.mitsinsar.cdb.protocol.discovery.PortFile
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
