package dev.cdb.cli.quit

import dev.cdb.cli.CommandFailure
import dev.cdb.protocol.discovery.PortFile

internal sealed interface QuitOutcome {
    data class Quit(
        val app: PortFile,
        val closedWindows: Int?,
    ) : QuitOutcome

    data class NoWindow(
        val app: PortFile,
    ) : QuitOutcome

    data class StillRunning(
        val app: PortFile,
        val timeoutMs: Long,
    ) : QuitOutcome

    data class Failed(
        val failure: CommandFailure,
    ) : QuitOutcome
}
