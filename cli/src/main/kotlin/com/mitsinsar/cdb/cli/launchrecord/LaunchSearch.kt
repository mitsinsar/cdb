package com.mitsinsar.cdb.cli.launchrecord

import com.mitsinsar.cdb.cli.CliText
import com.mitsinsar.cdb.cli.CommandFailure
import com.mitsinsar.cdb.cli.ExitCode
import com.mitsinsar.cdb.cli.selection.noAppRunning
import com.mitsinsar.cdb.protocol.discovery.PortFile
import java.nio.file.Path

internal data class LaunchSearch(
    val running: List<PortFile>,
    val records: List<LaunchRecord>,
    val query: String?,
)

internal fun noAppOrLaunchMatches(
    search: LaunchSearch,
    cdbHome: Path,
): CommandFailure {
    val query = search.query ?: return noAppRunning(cdbHome)
    val runningLabels = search.running.map { app -> CliText.appLabel(app.name, app.pid) }
    val launchLabels = search.records.map { record -> LaunchRecordText.launchLabel(record.name, record.launchId) }
    return CommandFailure(ExitCode.NO_APP, LaunchRecordText.noAppOrLaunch(query, runningLabels, launchLabels))
}
