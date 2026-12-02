package dev.cdb.cli.devices

import com.github.ajalt.clikt.core.Context
import dev.cdb.cli.AppCommand
import dev.cdb.cli.CliText
import dev.cdb.cli.discovery.LiveApp
import dev.cdb.cli.selection.noAppRunning
import dev.cdb.client.discovery.AppDirectory
import dev.cdb.protocol.discovery.PortFile
import dev.cdb.protocol.json.toJsonText

internal class DevicesCommand(
    private val directory: AppDirectory,
    probe: (PortFile) -> ProbeResult,
) : AppCommand(name = "devices") {
    private val lister = DeviceLister(directory, probe)

    override fun help(context: Context): String = CliText.DEVICES_HELP

    override fun helpEpilog(context: Context): String = CliText.DEVICES_EXAMPLE

    override fun run() {
        val listed = listedOrExit()
        listed.unresponsive.forEach { silent -> echo(unresponsiveWarning(silent), err = true) }
        if (listed.apps.isEmpty()) exitWithNoApps()
        echo(render(listed.apps))
    }

    private fun render(apps: List<LiveApp>): String {
        if (options.json) return DevicesPrinter.json(apps).toJsonText()
        return DevicesPrinter.text(apps)
    }

    private fun exitWithNoApps(): Nothing {
        if (options.json) echo(DevicesPrinter.json(emptyList()).toJsonText())
        exitWith(noAppRunning(directory.home))
    }

    private fun listedOrExit(): DeviceListing.Listed =
        when (val listing = lister.list()) {
            is DeviceListing.Listed -> listing
            is DeviceListing.Unreadable -> exitWith(listing.failure)
        }
}
