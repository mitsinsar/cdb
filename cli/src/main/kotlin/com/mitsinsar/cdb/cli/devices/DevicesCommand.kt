package com.mitsinsar.cdb.cli.devices

import com.github.ajalt.clikt.core.Context
import com.mitsinsar.cdb.cli.AppCommand
import com.mitsinsar.cdb.cli.CliText
import com.mitsinsar.cdb.cli.discovery.LiveApp
import com.mitsinsar.cdb.cli.selection.noAppRunning
import com.mitsinsar.cdb.client.discovery.AppDirectory
import com.mitsinsar.cdb.protocol.discovery.PortFile
import com.mitsinsar.cdb.protocol.json.toJsonText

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
