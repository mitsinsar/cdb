package com.mitsinsar.cdb.cli.quit

import com.mitsinsar.cdb.cli.CommandFailure
import com.mitsinsar.cdb.cli.DurationText
import com.mitsinsar.cdb.cli.ExitCode
import com.mitsinsar.cdb.cli.labelOf
import com.mitsinsar.cdb.cli.output.jsonNumber
import com.mitsinsar.cdb.cli.output.jsonNumberOrNull
import com.mitsinsar.cdb.cli.output.jsonObjectOf
import com.mitsinsar.cdb.protocol.discovery.PortFile
import com.mitsinsar.cdb.protocol.json.JsonBoolean
import com.mitsinsar.cdb.protocol.json.JsonObject
import com.mitsinsar.cdb.protocol.json.JsonString

internal object QuitPrinter {
    fun text(quit: QuitOutcome.Quit): String = QuitText.quit(labelOf(quit.app))

    fun json(quit: QuitOutcome.Quit): JsonObject = jsonOf(quit.app, quit.closedWindows, isKeptRunning = false)

    fun keptRunningJson(outcome: QuitOutcome.KeptRunning): JsonObject =
        jsonOf(outcome.app, outcome.closedWindows, isKeptRunning = true)

    fun keptRunning(outcome: QuitOutcome.KeptRunning): CommandFailure =
        CommandFailure(ExitCode.CHECK_FAILED, QuitText.keptRunning(labelOf(outcome.app)))

    fun noWindow(outcome: QuitOutcome.NoWindow): CommandFailure =
        CommandFailure(ExitCode.CHECK_FAILED, QuitText.noWindow(labelOf(outcome.app), outcome.app.pid))

    fun stillRunning(outcome: QuitOutcome.StillRunning): CommandFailure {
        val message = QuitText.stillRunning(labelOf(outcome.app), outcome.app.pid, DurationText.of(outcome.timeoutMs))
        return CommandFailure(ExitCode.CHECK_FAILED, message)
    }
}

private fun jsonOf(
    app: PortFile,
    closedWindows: Int?,
    isKeptRunning: Boolean,
): JsonObject =
    jsonObjectOf(
        "name" to JsonString(app.name),
        "pid" to jsonNumber(app.pid),
        "closedWindows" to jsonNumberOrNull(closedWindows?.toLong()),
        "keptRunning" to JsonBoolean(isKeptRunning),
        "forced" to JsonBoolean(false),
    )
