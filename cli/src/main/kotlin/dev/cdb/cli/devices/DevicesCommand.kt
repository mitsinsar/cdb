package dev.cdb.cli.devices

import com.github.ajalt.clikt.core.Context
import com.github.ajalt.clikt.core.ProgramResult
import dev.cdb.cli.AppCommand
import dev.cdb.cli.CliText
import dev.cdb.cli.ExitCode
import dev.cdb.cli.discovery.AppDirectory
import dev.cdb.cli.discovery.AppDirectoryException
import dev.cdb.cli.discovery.LiveApp
import dev.cdb.protocol.discovery.PortFile

internal class DevicesCommand(
    private val directory: AppDirectory,
    private val probe: (PortFile) -> ProbeResult,
) : AppCommand(name = "devices") {
    override fun help(context: Context): String = CliText.DEVICES_HELP

    override fun helpEpilog(context: Context): String = CliText.DEVICES_EXAMPLE

    override fun run() {
        val apps = findLiveAppsOrExit()
        if (apps.isEmpty()) exitWithNoApps()
        echo(render(apps))
    }

    private fun render(apps: List<LiveApp>): String {
        if (options.json) return DevicesPrinter.json(apps)
        return DevicesPrinter.text(apps)
    }

    private fun exitWithNoApps(): Nothing {
        if (options.json) echo(DevicesPrinter.json(emptyList()))
        echo(CliText.noAppRunning(directory.home), err = true)
        throw ProgramResult(ExitCode.NO_APP.value)
    }

    private fun findLiveAppsOrExit(): List<LiveApp> =
        try {
            findLiveApps()
        } catch (error: AppDirectoryException) {
            echo(error.message, err = true)
            throw ProgramResult(ExitCode.NO_APP.value)
        }

    private fun findLiveApps(): List<LiveApp> {
        val probed = directory.readLiveApps().map(probe)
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
