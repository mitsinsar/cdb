package com.mitsinsar.cdb.cli.logcat

import com.mitsinsar.cdb.cli.launchrecord.LaunchRecordStore
import com.mitsinsar.cdb.cli.selection.appsUnreadable
import com.mitsinsar.cdb.client.discovery.AppDirectory
import com.mitsinsar.cdb.client.discovery.RunningApps
import com.mitsinsar.cdb.client.discovery.readRunningApps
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
