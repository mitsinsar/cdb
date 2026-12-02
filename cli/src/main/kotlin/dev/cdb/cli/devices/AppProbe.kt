package dev.cdb.cli.devices

import dev.cdb.cli.discovery.AppInfo
import dev.cdb.cli.discovery.LiveApp
import dev.cdb.client.connection.ClientResult
import dev.cdb.client.connection.sendOnce
import dev.cdb.protocol.discovery.PortFile
import dev.cdb.protocol.request.Command
import dev.cdb.protocol.response.CommandResult
import dev.cdb.protocol.response.Response

internal fun probeApp(portFile: PortFile): ProbeResult = probeResultOf(portFile, sendOnce(portFile, Command.Info))

internal fun probeResultOf(
    portFile: PortFile,
    result: ClientResult,
): ProbeResult =
    when (result) {
        is ClientResult.Refused -> ProbeResult.Stale(portFile)
        is ClientResult.Unreachable -> ProbeResult.Unresponsive(LiveApp(portFile, AppInfo.Unknown), result.reason)
        is ClientResult.Answered -> ProbeResult.Alive(LiveApp(portFile, infoOf(result.outcome)))
    }

private fun infoOf(outcome: Response.Outcome): AppInfo {
    if (outcome !is Response.Outcome.Success) return AppInfo.Unknown
    val result = outcome.result as? CommandResult.InfoResult ?: return AppInfo.Unknown
    return AppInfo.Known(result.agentVersion, result.windowCount)
}
