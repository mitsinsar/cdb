package dev.cdb.cli.devices

import dev.cdb.cli.discovery.LiveApp

internal sealed interface ProbeResult {
    data class Alive(
        val app: LiveApp,
    ) : ProbeResult

    data object Stale : ProbeResult
}
