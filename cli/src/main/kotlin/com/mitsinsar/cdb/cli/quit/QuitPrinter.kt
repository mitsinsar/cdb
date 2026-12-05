package com.mitsinsar.cdb.cli.quit

import com.mitsinsar.cdb.cli.CommandFailure
import com.mitsinsar.cdb.cli.DurationText
import com.mitsinsar.cdb.cli.ExitCode
import com.mitsinsar.cdb.cli.kill.KillPrinter
import com.mitsinsar.cdb.cli.kill.KillReport
import com.mitsinsar.cdb.cli.kill.exitCode
import com.mitsinsar.cdb.cli.labelOf
import com.mitsinsar.cdb.cli.output.jsonNumber
import com.mitsinsar.cdb.cli.output.jsonNumberOrNull
import com.mitsinsar.cdb.cli.output.jsonObjectOf
import com.mitsinsar.cdb.cli.text.LINE_BREAK
import com.mitsinsar.cdb.protocol.discovery.PortFile
import com.mitsinsar.cdb.protocol.json.JsonBoolean
import com.mitsinsar.cdb.protocol.json.JsonObject
import com.mitsinsar.cdb.protocol.json.JsonString

private enum class QuitEnd { QUIT, KEPT_RUNNING, FORCED, FORCED_AT_TIMEOUT }

internal object QuitPrinter {
    fun text(quit: QuitOutcome.Quit): String = QuitText.quit(labelOf(quit.app))

    fun json(quit: QuitOutcome.Quit): JsonObject = jsonOf(quit.app, quit.closedWindows, QuitEnd.QUIT)

    fun keptRunningJson(outcome: QuitOutcome.KeptRunning): JsonObject =
        jsonOf(outcome.app, outcome.closedWindows, QuitEnd.KEPT_RUNNING)

    fun keptRunning(
        outcome: QuitOutcome.KeptRunning,
        names: QuitNames,
    ): CommandFailure = CommandFailure(ExitCode.CHECK_FAILED, QuitText.keptRunning(labelOf(outcome.app), names))

    fun noWindow(
        outcome: QuitOutcome.NoWindow,
        names: QuitNames,
    ): CommandFailure = CommandFailure(ExitCode.CHECK_FAILED, QuitText.noWindow(outcome.app, names))

    fun stillRunning(
        outcome: QuitOutcome.StillRunning,
        names: QuitNames,
    ): CommandFailure {
        val timeoutText = DurationText.of(outcome.timeoutMs)
        val message = QuitText.stillRunning(outcome.app, timeoutText, names)
        return CommandFailure(ExitCode.CHECK_FAILED, message)
    }

    fun stopFailure(report: KillReport): CommandFailure {
        val problems = KillPrinter.problems(report.checked, report.stopped, report.plan)
        return CommandFailure(report.exitCode(), problems.joinToString(LINE_BREAK))
    }
}

internal object ForcedQuitPrinter {
    fun text(outcome: QuitOutcome.Forced): String = QuitText.forced(labelOf(outcome.app), outcome.closedWindows)

    fun json(outcome: QuitOutcome.Forced): JsonObject = jsonOf(outcome.app, outcome.closedWindows, QuitEnd.FORCED)

    fun timeoutText(outcome: QuitOutcome.ForcedAtTimeout): String =
        QuitText.forcedAtTimeout(labelOf(outcome.app), DurationText.of(outcome.timeoutMs))

    fun timeoutJson(outcome: QuitOutcome.ForcedAtTimeout): JsonObject =
        jsonOf(outcome.app, outcome.closedWindows, QuitEnd.FORCED_AT_TIMEOUT)
}

private fun jsonOf(
    app: PortFile,
    closedWindows: Int?,
    end: QuitEnd,
): JsonObject =
    jsonObjectOf(
        "name" to JsonString(app.name),
        "pid" to jsonNumber(app.pid),
        "closedWindows" to jsonNumberOrNull(closedWindows?.toLong()),
        "keptRunning" to JsonBoolean(end == QuitEnd.KEPT_RUNNING || end == QuitEnd.FORCED),
        "forced" to JsonBoolean(end == QuitEnd.FORCED || end == QuitEnd.FORCED_AT_TIMEOUT),
    )
