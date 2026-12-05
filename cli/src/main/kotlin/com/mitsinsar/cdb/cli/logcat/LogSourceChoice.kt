package com.mitsinsar.cdb.cli.logcat

import com.mitsinsar.cdb.cli.CliText
import com.mitsinsar.cdb.cli.CommandFailure
import com.mitsinsar.cdb.cli.ExitCode
import com.mitsinsar.cdb.cli.launch.defaultLogFile
import com.mitsinsar.cdb.cli.launchrecord.LaunchRecord
import com.mitsinsar.cdb.cli.launchrecord.LaunchSearch
import com.mitsinsar.cdb.cli.launchrecord.findRecord
import com.mitsinsar.cdb.cli.launchrecord.noAppOrLaunchMatches
import com.mitsinsar.cdb.cli.selection.NoAppContext
import com.mitsinsar.cdb.cli.selection.selectionFailure
import com.mitsinsar.cdb.client.selection.AppSelection
import com.mitsinsar.cdb.client.selection.selectApp
import com.mitsinsar.cdb.protocol.discovery.PortFile
import java.nio.file.Path

internal sealed interface LogSourceChoice {
    data class LaunchLog(
        val path: Path,
        val appName: String,
        val pid: Long?,
        val isRunning: Boolean,
        val launchId: String,
    ) : LogSourceChoice

    data class Agent(
        val app: PortFile,
    ) : LogSourceChoice

    data class Failed(
        val failure: CommandFailure,
    ) : LogSourceChoice
}

internal fun appLabelOf(log: LogSourceChoice.LaunchLog): String {
    val pid = log.pid ?: return log.appName
    return CliText.appLabel(log.appName, pid)
}

internal data class SourceInputs(
    val running: List<PortFile>,
    val records: List<LaunchRecord>,
    val query: String?,
    val noAppContext: NoAppContext,
    val logExists: (Path) -> Boolean,
)

internal fun chooseLogSource(inputs: SourceInputs): LogSourceChoice =
    when (val selection = selectApp(inputs.running, inputs.query)) {
        is AppSelection.Selected -> runningSource(selection.app, inputs)
        is AppSelection.SeveralRunning -> LogSourceChoice.Failed(selectionFailure(selection, inputs.noAppContext))
        is AppSelection.NoMatch, AppSelection.NoneRunning -> recordedSource(inputs)
    }

private fun runningSource(
    app: PortFile,
    inputs: SourceInputs,
): LogSourceChoice {
    val launchId = app.launchId ?: return LogSourceChoice.Agent(app)
    val record = inputs.records.firstOrNull { record -> record.launchId == launchId }
    val path = logPathOf(record, launchId, inputs.noAppContext.cdbHome) ?: return LogSourceChoice.Agent(app)
    if (!inputs.logExists(path)) return LogSourceChoice.Agent(app)
    return LogSourceChoice.LaunchLog(path, app.name, app.pid, isRunning = true, launchId = launchId)
}

private fun recordedSource(inputs: SourceInputs): LogSourceChoice {
    val record = findRecord(inputs.records, inputs.query) ?: return LogSourceChoice.Failed(nothingMatches(inputs))
    val runningApp = inputs.running.firstOrNull { app -> app.launchId == record.launchId }
    if (runningApp != null) return runningSource(runningApp, inputs)
    val path = logPathOf(record, record.launchId, inputs.noAppContext.cdbHome) ?: return attachedWithoutLog(record)
    return LogSourceChoice.LaunchLog(path, record.name, record.pid, isRunning = false, launchId = record.launchId)
}

private fun logPathOf(
    record: LaunchRecord?,
    launchId: String,
    cdbHome: Path,
): Path? {
    if (record == null) return defaultLogFile(cdbHome, launchId)
    return record.logFile?.let(Path::of)
}

private fun attachedWithoutLog(record: LaunchRecord): LogSourceChoice =
    LogSourceChoice.Failed(CommandFailure(ExitCode.NO_APP, LogcatText.noLaunchLog(record.name, record.launchId)))

private fun nothingMatches(inputs: SourceInputs): CommandFailure =
    noAppOrLaunchMatches(LaunchSearch(inputs.running, inputs.records, inputs.query), inputs.noAppContext)
