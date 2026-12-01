package dev.cdb.cli.restart

import dev.cdb.cli.discovery.AppDirectory
import dev.cdb.cli.discovery.RunningApps
import dev.cdb.cli.discovery.readRunningApps
import dev.cdb.cli.launchrecord.LaunchRecordStore
import dev.cdb.cli.launchrecord.LaunchSearch
import dev.cdb.cli.selection.appsUnreadable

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
