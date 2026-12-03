package com.mitsinsar.cdb.cli.window

import com.mitsinsar.cdb.cli.CommandFailure
import com.mitsinsar.cdb.protocol.discovery.PortFile
import com.mitsinsar.cdb.protocol.window.WindowInfo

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
