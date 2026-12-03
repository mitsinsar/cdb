package com.mitsinsar.cdb.cli.restart

import com.mitsinsar.cdb.cli.launchrecord.LaunchRecordStore
import com.mitsinsar.cdb.cli.launchrecord.LaunchSearch
import com.mitsinsar.cdb.cli.selection.appsUnreadable
import com.mitsinsar.cdb.client.discovery.AppDirectory
import com.mitsinsar.cdb.client.discovery.RunningApps
import com.mitsinsar.cdb.client.discovery.readRunningApps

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
