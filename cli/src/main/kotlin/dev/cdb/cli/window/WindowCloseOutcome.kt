package dev.cdb.cli.window

import dev.cdb.cli.CommandFailure
import dev.cdb.protocol.discovery.PortFile
import dev.cdb.protocol.window.WindowInfo

internal sealed interface WindowCloseOutcome {
    data class Closed(
        val app: PortFile,
        val window: WindowInfo?,
        val hasAppExited: Boolean,
    ) : WindowCloseOutcome

    data class StillOpen(
        val app: PortFile,
        val window: WindowInfo,
        val timeoutMs: Long,
    ) : WindowCloseOutcome

    data class Refused(
        val failure: CommandFailure,
    ) : WindowCloseOutcome
}
