package com.mitsinsar.cdb.cli.restart

import com.mitsinsar.cdb.cli.CommandFailure
import com.mitsinsar.cdb.cli.ExitCode
import com.mitsinsar.cdb.cli.labelOf
import com.mitsinsar.cdb.cli.launchrecord.LaunchRecord
import com.mitsinsar.cdb.cli.launchrecord.LaunchSearch
import com.mitsinsar.cdb.cli.launchrecord.findRecord
import com.mitsinsar.cdb.cli.launchrecord.launchRecordPath
import com.mitsinsar.cdb.cli.launchrecord.noAppOrLaunchMatches
import com.mitsinsar.cdb.cli.selection.NoAppContext
import com.mitsinsar.cdb.cli.selection.selectionFailure
import com.mitsinsar.cdb.client.selection.AppSelection
import com.mitsinsar.cdb.client.selection.selectApp
import com.mitsinsar.cdb.protocol.discovery.PortFile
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
    noAppContext: NoAppContext,
): RestartTarget =
    when (val selection = selectApp(search.running, search.query)) {
        is AppSelection.Selected -> runningTarget(selection.app, search, noAppContext.cdbHome)
        is AppSelection.SeveralRunning -> RestartTarget.NotFound(selectionFailure(selection, noAppContext))
        is AppSelection.NoMatch, AppSelection.NoneRunning -> recordedTarget(search, noAppContext)
    }

private fun runningTarget(
    app: PortFile,
    search: LaunchSearch,
    cdbHome: Path,
): RestartTarget {
    if (app.isAttached && app.launchId == null) return refused(RestartRefusalText.attached(labelOf(app)))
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
    noAppContext: NoAppContext,
): RestartTarget {
    val record = findRecord(search.records, search.query)
    if (record == null) return RestartTarget.NotFound(noAppOrLaunchMatches(search, noAppContext))
    val runningApp = search.running.firstOrNull { app -> app.launchId == record.launchId }
    if (runningApp != null) return runningTarget(runningApp, search, noAppContext.cdbHome)
    return RestartTarget.Stopped(record)
}

private fun refused(message: String): RestartTarget = RestartTarget.Refused(CommandFailure(ExitCode.BAD_USAGE, message))
