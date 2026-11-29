package dev.cdb.cli.mcp

import dev.cdb.cli.devices.DeviceListing
import dev.cdb.cli.devices.DevicesPrinter
import dev.cdb.cli.devices.unresponsiveWarning
import dev.cdb.cli.selection.noAppRunning
import dev.cdb.mcp.tools.cdb.ToolAnswer
import java.nio.file.Path

internal fun devicesAnswer(
    listing: DeviceListing,
    cdbHome: Path,
): ToolAnswer =
    when (listing) {
        is DeviceListing.Unreadable -> failedWith(listing.failure)
        is DeviceListing.Listed -> listedAnswer(listing, cdbHome)
    }

private fun listedAnswer(
    listed: DeviceListing.Listed,
    cdbHome: Path,
): ToolAnswer {
    if (listed.apps.isEmpty()) return failedWith(noAppRunning(cdbHome))
    val warnings = listed.unresponsive.map(::unresponsiveWarning)
    return succeeded(DevicesPrinter.text(listed.apps), DevicesPrinter.json(listed.apps), warnings)
}
