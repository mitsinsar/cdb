package dev.cdb.cli.mcp

import dev.cdb.cli.logcat.LogLine
import dev.cdb.cli.logcat.LogPrinter
import dev.cdb.cli.output.jsonNumber
import dev.cdb.cli.output.jsonObjectOf
import dev.cdb.cli.text.LINE_BREAK
import dev.cdb.mcp.tools.cdb.ToolAnswer
import dev.cdb.protocol.json.JsonArray
import dev.cdb.protocol.json.JsonString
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
