package dev.cdb.cli.devices

import dev.cdb.cli.discovery.LiveApp
import dev.cdb.protocol.discovery.PortFile

internal sealed interface ProbeResult {
    data class Alive(
        val app: LiveApp,
    ) : ProbeResult

    data class Unresponsive(
        val app: LiveApp,
        val reason: String,
    ) : ProbeResult

    data class Stale(
        val portFile: PortFile,
    ) : ProbeResult
}
