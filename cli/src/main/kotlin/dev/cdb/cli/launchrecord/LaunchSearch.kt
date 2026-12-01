package dev.cdb.cli.launchrecord

import dev.cdb.cli.CliText
import dev.cdb.cli.CommandFailure
import dev.cdb.cli.ExitCode
import dev.cdb.cli.selection.noAppRunning
import dev.cdb.protocol.discovery.PortFile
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
