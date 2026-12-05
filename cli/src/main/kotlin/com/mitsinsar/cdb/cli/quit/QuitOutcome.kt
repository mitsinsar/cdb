package com.mitsinsar.cdb.cli.quit

import com.mitsinsar.cdb.cli.CommandFailure
import com.mitsinsar.cdb.protocol.discovery.PortFile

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
        val closedWindows: Int?,
    ) : QuitOutcome

    data class KeptRunning(
        val app: PortFile,
        val closedWindows: Int?,
    ) : QuitOutcome

    data class Forced(
        val app: PortFile,
        val closedWindows: Int?,
    ) : QuitOutcome

    data class ForcedAtTimeout(
        val app: PortFile,
        val timeoutMs: Long,
        val closedWindows: Int?,
    ) : QuitOutcome

    data class Failed(
        val failure: CommandFailure,
    ) : QuitOutcome
}
