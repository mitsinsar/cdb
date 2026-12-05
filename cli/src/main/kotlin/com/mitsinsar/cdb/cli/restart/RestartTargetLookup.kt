package com.mitsinsar.cdb.cli.restart

import com.mitsinsar.cdb.cli.launchrecord.LaunchLookup
import com.mitsinsar.cdb.cli.launchrecord.LaunchSearch
import com.mitsinsar.cdb.cli.selection.NoAppContext
import com.mitsinsar.cdb.cli.selection.appsUnreadable
import com.mitsinsar.cdb.cli.selection.noAppContextOf
import com.mitsinsar.cdb.client.discovery.RunningApps
import com.mitsinsar.cdb.client.discovery.readRunningApps

internal fun restartTargetFor(
    lookup: LaunchLookup,
    query: String?,
): RestartTarget =
    when (val running = readRunningApps(lookup.directory)) {
        is RunningApps.Listed -> {
            chooseRestartTarget(launchSearchOf(lookup, running, query), noAppContextIn(lookup, running))
        }

        is RunningApps.Unreadable -> {
            RestartTarget.NotFound(appsUnreadable(running))
        }
    }

private fun launchSearchOf(
    lookup: LaunchLookup,
    running: RunningApps.Listed,
    query: String?,
): LaunchSearch = LaunchSearch(running.apps, lookup.records.list(), query)

private fun noAppContextIn(
    lookup: LaunchLookup,
    running: RunningApps.Listed,
): NoAppContext = noAppContextOf(lookup.directory, running, lookup.diagnoseNoApp)
