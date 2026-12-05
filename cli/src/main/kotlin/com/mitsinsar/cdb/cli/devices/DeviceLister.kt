package com.mitsinsar.cdb.cli.devices

import com.mitsinsar.cdb.cli.CliText
import com.mitsinsar.cdb.cli.CommandFailure
import com.mitsinsar.cdb.cli.discovery.LiveApp
import com.mitsinsar.cdb.cli.selection.DiagnoseNoApp
import com.mitsinsar.cdb.cli.selection.NoAppContext
import com.mitsinsar.cdb.cli.selection.appsUnreadable
import com.mitsinsar.cdb.cli.selection.noAppContextOf
import com.mitsinsar.cdb.client.discovery.AppDirectory
import com.mitsinsar.cdb.client.discovery.RunningApps
import com.mitsinsar.cdb.client.discovery.readRunningApps
import com.mitsinsar.cdb.protocol.discovery.PortFile

internal sealed interface DeviceListing {
    data class Listed(
        val apps: List<LiveApp>,
        val unresponsive: List<ProbeResult.Unresponsive>,
        val noAppContext: NoAppContext,
    ) : DeviceListing

    data class Unreadable(
        val failure: CommandFailure,
    ) : DeviceListing
}

internal class DeviceLister(
    private val directory: AppDirectory,
    private val probe: (PortFile) -> ProbeResult,
    private val diagnoseNoApp: DiagnoseNoApp,
) {
    fun list(): DeviceListing =
        when (val running = readRunningApps(directory)) {
            is RunningApps.Listed -> probeAll(running)
            is RunningApps.Unreadable -> DeviceListing.Unreadable(appsUnreadable(running))
        }

    private fun probeAll(running: RunningApps.Listed): DeviceListing.Listed {
        val probed = running.apps.map(probe)
        val stale = probed.filterIsInstance<ProbeResult.Stale>().map { result -> result.portFile }
        stale.forEach(directory::removeStale)
        val apps = probed.mapNotNull(::appOf)
        val noAppContext = noAppContextOf(directory, reachableAfterProbe(running, apps, stale), diagnoseNoApp)
        return DeviceListing.Listed(apps, probed.filterIsInstance<ProbeResult.Unresponsive>(), noAppContext)
    }

    private fun reachableAfterProbe(
        running: RunningApps.Listed,
        apps: List<LiveApp>,
        stale: List<PortFile>,
    ): RunningApps.Listed {
        val removedCount = stale.count { portFile -> !directory.hasPortFile(portFile) }
        return RunningApps.Listed(apps.map(LiveApp::portFile), running.removedCount + removedCount)
    }
}

internal fun unresponsiveWarning(silent: ProbeResult.Unresponsive): String {
    val portFile = silent.app.portFile
    return CliText.unresponsiveApp(portFile.name, portFile.pid, silent.reason)
}

private fun appOf(result: ProbeResult): LiveApp? =
    when (result) {
        is ProbeResult.Alive -> result.app
        is ProbeResult.Unresponsive -> result.app
        is ProbeResult.Stale -> null
    }
