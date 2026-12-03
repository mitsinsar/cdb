package com.mitsinsar.cdb.cli.restart

import com.mitsinsar.cdb.cli.launch.LaunchPrinter
import com.mitsinsar.cdb.cli.output.jsonNumber
import com.mitsinsar.cdb.protocol.codec.wireName
import com.mitsinsar.cdb.protocol.json.JsonObject
import com.mitsinsar.cdb.protocol.json.JsonString

private fun summaryOf(restarted: RestartOutcome.Restarted): String {
    val app = restarted.app.portFile
    if (restarted.stopped == PreviousStop.NOT_RUNNING) return RestartText.startedAgain(app.name, app.pid)
    return RestartText.restarted(app.name, restarted.previousPid, app.pid)
}

internal object RestartPrinter {
    fun text(restarted: RestartOutcome.Restarted): String =
        RestartText.withLog(summaryOf(restarted), restarted.app.logFile?.toString())

    fun json(restarted: RestartOutcome.Restarted): JsonObject {
        val launchFields = LaunchPrinter.json(restarted.app).fields
        val restartFields =
            mapOf(
                "previousPid" to jsonNumber(restarted.previousPid),
                "stopped" to JsonString(restarted.stopped.wireName()),
            )
        return JsonObject(launchFields + restartFields)
    }
}
