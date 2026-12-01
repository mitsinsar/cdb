package dev.cdb.cli.logcat

import dev.cdb.cli.discovery.AppDirectory
import dev.cdb.cli.discovery.RunningApps
import dev.cdb.cli.discovery.readRunningApps
import dev.cdb.cli.launchrecord.LaunchRecordStore
import dev.cdb.cli.selection.appsUnreadable
import java.nio.file.Files

internal fun logSourceFor(
    directory: AppDirectory,
    records: LaunchRecordStore,
    query: String?,
): LogSourceChoice {
    val running =
        when (val apps = readRunningApps(directory)) {
            is RunningApps.Listed -> apps.apps
            is RunningApps.Unreadable -> return LogSourceChoice.Failed(appsUnreadable(apps))
        }
    return chooseLogSource(SourceInputs(running, records.list(), query, directory.home, Files::exists))
}
