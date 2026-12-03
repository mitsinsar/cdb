package com.mitsinsar.cdb.cli.quit

import com.mitsinsar.cdb.cli.CommandFailure
import com.mitsinsar.cdb.cli.DurationText
import com.mitsinsar.cdb.cli.ExitCode
import com.mitsinsar.cdb.cli.labelOf
import com.mitsinsar.cdb.cli.output.jsonNumber
import com.mitsinsar.cdb.cli.output.jsonNumberOrNull
import com.mitsinsar.cdb.cli.output.jsonObjectOf
import com.mitsinsar.cdb.protocol.json.JsonObject
import com.mitsinsar.cdb.protocol.json.JsonString

internal object QuitPrinter {
    fun text(quit: QuitOutcome.Quit): String = QuitText.quit(labelOf(quit.app))

    fun json(quit: QuitOutcome.Quit): JsonObject =
        jsonObjectOf(
            "name" to JsonString(quit.app.name),
            "pid" to jsonNumber(quit.app.pid),
            "closedWindows" to jsonNumberOrNull(quit.closedWindows?.toLong()),
        )

    fun noWindow(outcome: QuitOutcome.NoWindow): CommandFailure =
        CommandFailure(ExitCode.CHECK_FAILED, QuitText.noWindow(labelOf(outcome.app), outcome.app.pid))

    fun stillRunning(outcome: QuitOutcome.StillRunning): CommandFailure {
        val message = QuitText.stillRunning(labelOf(outcome.app), outcome.app.pid, DurationText.of(outcome.timeoutMs))
        return CommandFailure(ExitCode.CHECK_FAILED, message)
    }
}
