package dev.cdb.cli.window

import dev.cdb.cli.CommandFailure
import dev.cdb.cli.ExitCode
import dev.cdb.cli.labelOf
import dev.cdb.protocol.request.WindowSelector

internal fun closedText(
    closed: WindowCloseOutcome.Closed,
    asked: WindowSelector?,
): String {
    val window = closed.window ?: return WindowCloseText.closedAppExited(windowNameOf(asked), labelOf(closed.app))
    return WindowCloseText.closed(windowSubject(window, closed.app))
}

internal fun stillOpenFailure(open: WindowCloseOutcome.StillOpen): CommandFailure =
    CommandFailure(ExitCode.CHECK_FAILED, WindowFailureText.stillOpen(open, windowSubject(open.window, open.app)))
