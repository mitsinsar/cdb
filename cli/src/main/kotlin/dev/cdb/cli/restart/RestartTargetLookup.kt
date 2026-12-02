package dev.cdb.cli.restart

import dev.cdb.cli.launchrecord.LaunchRecordStore
import dev.cdb.cli.launchrecord.LaunchSearch
import dev.cdb.cli.selection.appsUnreadable
import dev.cdb.client.discovery.AppDirectory
import dev.cdb.client.discovery.RunningApps
import dev.cdb.client.discovery.readRunningApps

internal fun restartTargetFor(
    directory: AppDirectory,
    records: LaunchRecordStore,
    query: String?,
): RestartTarget {
    val running =
        when (val apps = readRunningApps(directory)) {
            is RunningApps.Listed -> apps.apps
            is RunningApps.Unreadable -> return RestartTarget.NotFound(appsUnreadable(apps))
        }
    return chooseRestartTarget(LaunchSearch(running, records.list(), query), directory.home)
}
