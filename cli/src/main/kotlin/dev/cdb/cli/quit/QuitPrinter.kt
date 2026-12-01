package dev.cdb.cli.quit

import dev.cdb.cli.CommandFailure
import dev.cdb.cli.DurationText
import dev.cdb.cli.ExitCode
import dev.cdb.cli.labelOf
import dev.cdb.cli.output.jsonNumber
import dev.cdb.cli.output.jsonObjectOf
import dev.cdb.protocol.json.JsonNull
import dev.cdb.protocol.json.JsonObject
import dev.cdb.protocol.json.JsonString
import dev.cdb.protocol.json.JsonValue

internal object QuitPrinter {
    fun text(quit: QuitOutcome.Quit): String = QuitText.quit(labelOf(quit.app))

    fun json(quit: QuitOutcome.Quit): JsonObject =
        jsonObjectOf(
            "name" to JsonString(quit.app.name),
            "pid" to jsonNumber(quit.app.pid),
            "closedWindows" to windowsJson(quit.closedWindows),
        )

    fun noWindow(outcome: QuitOutcome.NoWindow): CommandFailure =
        CommandFailure(ExitCode.CHECK_FAILED, QuitText.noWindow(labelOf(outcome.app), outcome.app.pid))

    fun stillRunning(outcome: QuitOutcome.StillRunning): CommandFailure {
        val message = QuitText.stillRunning(labelOf(outcome.app), outcome.app.pid, DurationText.of(outcome.timeoutMs))
        return CommandFailure(ExitCode.CHECK_FAILED, message)
    }
}

private fun windowsJson(closedWindows: Int?): JsonValue {
    if (closedWindows == null) return JsonNull
    return jsonNumber(closedWindows.toLong())
}
