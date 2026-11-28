package dev.cdb.cli.devices

import com.github.ajalt.clikt.core.Context
import dev.cdb.cli.AppCommand
import dev.cdb.cli.CliText
import dev.cdb.cli.discovery.AppDirectory
import dev.cdb.cli.discovery.LiveApp
import dev.cdb.cli.discovery.RunningApps
import dev.cdb.cli.discovery.readRunningApps
import dev.cdb.cli.selection.appsUnreadable
import dev.cdb.cli.selection.noAppRunning
import dev.cdb.protocol.discovery.PortFile

internal class DevicesCommand(
    private val directory: AppDirectory,
    private val probe: (PortFile) -> ProbeResult,
) : AppCommand(name = "devices") {
    override fun help(context: Context): String = CliText.DEVICES_HELP

    override fun helpEpilog(context: Context): String = CliText.DEVICES_EXAMPLE

    override fun run() {
        val apps = probeAll(readPortFilesOrExit())
        if (apps.isEmpty()) exitWithNoApps()
        echo(render(apps))
    }

    private fun render(apps: List<LiveApp>): String {
        if (options.json) return DevicesPrinter.json(apps)
        return DevicesPrinter.text(apps)
    }

    private fun exitWithNoApps(): Nothing {
        if (options.json) echo(DevicesPrinter.json(emptyList()))
        exitWith(noAppRunning(directory.home))
    }

    private fun readPortFilesOrExit(): List<PortFile> =
        when (val running = readRunningApps(directory)) {
            is RunningApps.Listed -> running.apps
            is RunningApps.Unreadable -> exitWith(appsUnreadable(running))
        }

    private fun probeAll(portFiles: List<PortFile>): List<LiveApp> {
        val probed = portFiles.map(probe)
        probed.filterIsInstance<ProbeResult.Stale>().forEach { stale -> directory.removeStale(stale.portFile) }
        probed.filterIsInstance<ProbeResult.Unresponsive>().forEach { silent -> warnUnresponsive(silent) }
        return probed.mapNotNull(::appOf)
    }

    private fun warnUnresponsive(silent: ProbeResult.Unresponsive) {
        val portFile = silent.app.portFile
        echo(CliText.unresponsiveApp(portFile.name, portFile.pid, silent.reason), err = true)
    }

    private fun appOf(result: ProbeResult): LiveApp? =
        when (result) {
            is ProbeResult.Alive -> result.app
            is ProbeResult.Unresponsive -> result.app
            is ProbeResult.Stale -> null
        }
}
