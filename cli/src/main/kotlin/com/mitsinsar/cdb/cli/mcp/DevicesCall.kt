package com.mitsinsar.cdb.cli.mcp

import com.mitsinsar.cdb.cli.devices.DeviceListing
import com.mitsinsar.cdb.cli.devices.DevicesPrinter
import com.mitsinsar.cdb.cli.devices.unresponsiveWarning
import com.mitsinsar.cdb.cli.selection.noAppRunning
import com.mitsinsar.cdb.mcp.tools.cdb.ToolAnswer

internal fun devicesAnswer(listing: DeviceListing): ToolAnswer =
    when (listing) {
        is DeviceListing.Unreadable -> failedWith(listing.failure)
        is DeviceListing.Listed -> listedAnswer(listing)
    }

private fun listedAnswer(listed: DeviceListing.Listed): ToolAnswer {
    if (listed.apps.isEmpty()) return failedWith(noAppRunning(listed.noAppContext))
    val warnings = listed.unresponsive.map(::unresponsiveWarning)
    return succeeded(DevicesPrinter.text(listed.apps), DevicesPrinter.json(listed.apps), warnings)
}
