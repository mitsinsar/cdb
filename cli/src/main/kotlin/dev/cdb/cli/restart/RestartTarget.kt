package dev.cdb.cli.restart

import dev.cdb.cli.CommandFailure
import dev.cdb.cli.ExitCode
import dev.cdb.cli.labelOf
import dev.cdb.cli.launchrecord.LaunchRecord
import dev.cdb.cli.launchrecord.LaunchSearch
import dev.cdb.cli.launchrecord.findRecord
import dev.cdb.cli.launchrecord.launchRecordPath
import dev.cdb.cli.launchrecord.noAppOrLaunchMatches
import dev.cdb.cli.selection.selectionFailure
import dev.cdb.client.selection.AppSelection
import dev.cdb.client.selection.selectApp
import dev.cdb.protocol.discovery.PortFile
import java.nio.file.Path

internal sealed interface RestartTarget {
    data class Running(
        val app: PortFile,
        val record: LaunchRecord,
        val sameLaunch: List<PortFile>,
    ) : RestartTarget

    data class Stopped(
        val record: LaunchRecord,
    ) : RestartTarget

    data class Refused(
        val failure: CommandFailure,
    ) : RestartTarget

    data class NotFound(
        val failure: CommandFailure,
    ) : RestartTarget
}

internal fun chooseRestartTarget(
    search: LaunchSearch,
    cdbHome: Path,
): RestartTarget =
    when (val selection = selectApp(search.running, search.query)) {
        is AppSelection.Selected -> runningTarget(selection.app, search, cdbHome)
        is AppSelection.SeveralRunning -> RestartTarget.NotFound(selectionFailure(selection, cdbHome))
        is AppSelection.NoMatch, AppSelection.NoneRunning -> recordedTarget(search, cdbHome)
    }

private fun runningTarget(
    app: PortFile,
    search: LaunchSearch,
    cdbHome: Path,
): RestartTarget {
    if (app.isAttached) return refused(RestartRefusalText.attached(labelOf(app)))
    val launchId = app.launchId ?: return refused(RestartRefusalText.notLaunched(labelOf(app)))
    val record = search.records.firstOrNull { record -> record.launchId == launchId }
    if (record == null) {
        return refused(RestartRefusalText.recordMissing(labelOf(app), app.pid, launchRecordPath(cdbHome, launchId)))
    }
    val sameLaunch = search.running.filter { other -> other.launchId == launchId }
    return RestartTarget.Running(app, record, sameLaunch)
}

private fun recordedTarget(
    search: LaunchSearch,
    cdbHome: Path,
): RestartTarget {
    val record = findRecord(search.records, search.query)
    if (record == null) return RestartTarget.NotFound(noAppOrLaunchMatches(search, cdbHome))
    val runningApp = search.running.firstOrNull { app -> app.launchId == record.launchId }
    if (runningApp != null) return runningTarget(runningApp, search, cdbHome)
    return RestartTarget.Stopped(record)
}

private fun refused(message: String): RestartTarget = RestartTarget.Refused(CommandFailure(ExitCode.BAD_USAGE, message))
