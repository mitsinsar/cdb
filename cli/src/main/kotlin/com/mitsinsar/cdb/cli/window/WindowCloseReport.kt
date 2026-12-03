package com.mitsinsar.cdb.cli.window

import com.mitsinsar.cdb.cli.CommandFailure
import com.mitsinsar.cdb.cli.ExitCode
import com.mitsinsar.cdb.cli.labelOf
import com.mitsinsar.cdb.protocol.request.WindowSelector

internal fun closedText(
    closed: WindowCloseOutcome.Closed,
    asked: WindowSelector?,
): String {
    val window = closed.window ?: return WindowCloseText.closedAppExited(windowNameOf(asked), labelOf(closed.app))
    return WindowCloseText.closed(windowSubject(window, closed.app))
}

internal fun stillOpenFailure(open: WindowCloseOutcome.StillOpen): CommandFailure =
    CommandFailure(ExitCode.CHECK_FAILED, WindowFailureText.stillOpen(open, windowSubject(open.window, open.app)))
