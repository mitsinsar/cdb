package com.mitsinsar.cdb.cli.devices

import com.mitsinsar.cdb.cli.CliText
import com.mitsinsar.cdb.cli.CommandFailure
import com.mitsinsar.cdb.cli.discovery.LiveApp
import com.mitsinsar.cdb.cli.selection.appsUnreadable
import com.mitsinsar.cdb.client.discovery.AppDirectory
import com.mitsinsar.cdb.client.discovery.RunningApps
import com.mitsinsar.cdb.client.discovery.readRunningApps
import com.mitsinsar.cdb.protocol.discovery.PortFile

internal sealed interface DeviceListing {
    data class Listed(
        val apps: List<LiveApp>,
        val unresponsive: List<ProbeResult.Unresponsive>,
    ) : DeviceListing

    data class Unreadable(
        val failure: CommandFailure,
    ) : DeviceListing
}

internal class DeviceLister(
    private val directory: AppDirectory,
    private val probe: (PortFile) -> ProbeResult,
) {
    fun list(): DeviceListing =
        when (val running = readRunningApps(directory)) {
            is RunningApps.Listed -> probeAll(running.apps)
            is RunningApps.Unreadable -> DeviceListing.Unreadable(appsUnreadable(running))
        }

    private fun probeAll(portFiles: List<PortFile>): DeviceListing.Listed {
        val probed = portFiles.map(probe)
        probed.filterIsInstance<ProbeResult.Stale>().forEach { stale -> directory.removeStale(stale.portFile) }
        return DeviceListing.Listed(probed.mapNotNull(::appOf), probed.filterIsInstance<ProbeResult.Unresponsive>())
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
