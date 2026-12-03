package com.mitsinsar.cdb.cli.mcp

import com.mitsinsar.cdb.cli.logcat.LogLine
import com.mitsinsar.cdb.cli.logcat.LogPrinter
import com.mitsinsar.cdb.cli.output.jsonNumber
import com.mitsinsar.cdb.cli.output.jsonObjectOf
import com.mitsinsar.cdb.cli.text.LINE_BREAK
import com.mitsinsar.cdb.mcp.tools.cdb.ToolAnswer
import com.mitsinsar.cdb.protocol.json.JsonArray
import com.mitsinsar.cdb.protocol.json.JsonString
import java.time.ZoneId

internal const val AGENT_SOURCE = "agent"
internal const val LAUNCH_LOG_SOURCE = "launchLog"

internal data class LogsRead(
    val source: ReadSource,
    val lines: List<LogLine>,
    val notes: List<String>,
)

internal data class LogsReport(
    val sourceName: String,
    val notes: List<String>,
    val shown: List<LogLine>,
    val lastSeq: Long,
)

internal fun logsAnswer(
    report: LogsReport,
    zone: ZoneId,
): ToolAnswer {
    val text = (report.notes + report.shown.map { line -> LogPrinter.text(line, zone) }).joinToString(LINE_BREAK)
    val json =
        jsonObjectOf(
            "source" to JsonString(report.sourceName),
            "notes" to JsonArray(report.notes.map(::JsonString)),
            "lines" to JsonArray(report.shown.map(LogPrinter::json)),
            "lastSeq" to jsonNumber(report.lastSeq),
        )
    return succeeded(text, json)
}
