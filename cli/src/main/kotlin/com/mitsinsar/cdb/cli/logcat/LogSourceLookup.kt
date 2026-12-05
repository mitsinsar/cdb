package com.mitsinsar.cdb.cli.logcat

import com.mitsinsar.cdb.cli.launchrecord.LaunchLookup
import com.mitsinsar.cdb.cli.selection.appsUnreadable
import com.mitsinsar.cdb.cli.selection.noAppContextOf
import com.mitsinsar.cdb.client.discovery.RunningApps
import com.mitsinsar.cdb.client.discovery.readRunningApps
import java.nio.file.Files

internal fun logSourceFor(
    lookup: LaunchLookup,
    query: String?,
): LogSourceChoice =
    when (val running = readRunningApps(lookup.directory)) {
        is RunningApps.Listed -> chooseLogSource(sourceInputsOf(lookup, running, query))
        is RunningApps.Unreadable -> LogSourceChoice.Failed(appsUnreadable(running))
    }

private fun sourceInputsOf(
    lookup: LaunchLookup,
    running: RunningApps.Listed,
    query: String?,
): SourceInputs {
    val noAppContext = noAppContextOf(lookup.directory, running, lookup.diagnoseNoApp)
    return SourceInputs(running.apps, lookup.records.list(), query, noAppContext, Files::exists)
}
