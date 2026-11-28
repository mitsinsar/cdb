package dev.cdb.cli.devices

import com.github.ajalt.clikt.core.CliktCommand
import com.github.ajalt.clikt.core.Context
import com.github.ajalt.clikt.core.ProgramResult
import com.github.ajalt.clikt.core.requireObject
import dev.cdb.cli.CliText
import dev.cdb.cli.ExitCode
import dev.cdb.cli.GlobalOptions
import dev.cdb.cli.discovery.AppDirectory
import dev.cdb.cli.discovery.LiveApp
import dev.cdb.protocol.discovery.PortFile

internal class DevicesCommand(
    private val directory: AppDirectory,
    private val probe: (PortFile) -> ProbeResult,
) : CliktCommand(name = "devices") {
    private val options by requireObject<GlobalOptions>()

    override fun help(context: Context): String = CliText.DEVICES_HELP

    override fun helpEpilog(context: Context): String = CliText.DEVICES_EXAMPLE

    override fun run() {
        val apps = findLiveApps()
        if (apps.isEmpty()) {
            echo(CliText.noAppRunning(directory.home), err = true)
            throw ProgramResult(ExitCode.NO_APP.value)
        }
        echo(if (options.json) DevicesPrinter.json(apps) else DevicesPrinter.text(apps))
    }

    private fun findLiveApps(): List<LiveApp> {
        val probed = directory.readLiveApps().map { portFile -> portFile to probe(portFile) }
        probed.forEach { (portFile, result) -> if (result is ProbeResult.Stale) directory.removeStale(portFile) }
        return probed.mapNotNull { (_, result) -> (result as? ProbeResult.Alive)?.app }
    }
}
