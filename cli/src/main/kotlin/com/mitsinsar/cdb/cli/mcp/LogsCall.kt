package com.mitsinsar.cdb.cli.mcp

import com.mitsinsar.cdb.cli.launchrecord.LaunchLookup
import com.mitsinsar.cdb.cli.logcat.AgentLogReader
import com.mitsinsar.cdb.cli.logcat.AgentLogSender
import com.mitsinsar.cdb.cli.logcat.FilterOutcome
import com.mitsinsar.cdb.cli.logcat.LEVEL_NAMES
import com.mitsinsar.cdb.cli.logcat.LaunchLogReader
import com.mitsinsar.cdb.cli.logcat.LogFilter
import com.mitsinsar.cdb.cli.logcat.LogLine
import com.mitsinsar.cdb.cli.logcat.LogQuery
import com.mitsinsar.cdb.cli.logcat.LogRead
import com.mitsinsar.cdb.cli.logcat.LogReader
import com.mitsinsar.cdb.cli.logcat.LogSourceChoice
import com.mitsinsar.cdb.cli.logcat.LogcatChoice
import com.mitsinsar.cdb.cli.logcat.LogcatFlagValues
import com.mitsinsar.cdb.cli.logcat.LogcatNoteText
import com.mitsinsar.cdb.cli.logcat.LogcatSetup
import com.mitsinsar.cdb.cli.logcat.LogcatText
import com.mitsinsar.cdb.cli.logcat.chooseLogcat
import com.mitsinsar.cdb.cli.logcat.lastLines
import com.mitsinsar.cdb.cli.logcat.logSourceFor
import com.mitsinsar.cdb.client.discovery.AppDirectory
import com.mitsinsar.cdb.mcp.tools.cdb.LogsRequest
import com.mitsinsar.cdb.mcp.tools.cdb.ToolAnswer
import com.mitsinsar.cdb.protocol.response.LogLevel

internal const val MCP_LOGS_DEFAULT_LIMIT = 200

internal data class ReadSource(
    val name: String,
    val reader: LogReader,
    val newCaptureNote: String?,
)

private data class AskedLogs(
    val request: LogsRequest,
    val query: LogQuery,
)

internal class LogsCall(
    private val directory: AppDirectory,
    private val setup: LogcatSetup,
) {
    fun logs(request: LogsRequest): ToolAnswer =
        when (val choice = chooseLogcat(flagValuesOf(request))) {
            is LogcatChoice.Invalid -> ToolAnswer.InvalidArguments(choice.problem)
            is LogcatChoice.Chosen -> readLogs(AskedLogs(request, choice.query))
        }

    private fun readLogs(asked: AskedLogs): ToolAnswer =
        when (
            val source =
                logSourceFor(
                    LaunchLookup(directory, setup.records, setup.diagnoseNoApp),
                    asked.request.app,
                )
        ) {
            is LogSourceChoice.Failed -> failedWith(source.failure)
            is LogSourceChoice.LaunchLog -> answer(asked, launchSourceOf(source))
            is LogSourceChoice.Agent -> answer(asked, agentSourceOf(source))
        }

    private fun launchSourceOf(source: LogSourceChoice.LaunchLog): ReadSource =
        ReadSource(LAUNCH_LOG_SOURCE, LaunchLogReader(source, setup.isAlive), newCaptureNote = null)

    private fun agentSourceOf(source: LogSourceChoice.Agent): ReadSource {
        val reader = AgentLogReader(source.app, AgentLogSender(setup.runner, source.app)::send, setup.awaitExit)
        return ReadSource(AGENT_SOURCE, reader, LogcatNoteText.captureStarted(source.app.name))
    }

    private fun answer(
        asked: AskedLogs,
        source: ReadSource,
    ): ToolAnswer {
        val read =
            when (val result = source.reader.readNew()) {
                is LogRead.Lines -> LogsRead(source, result.lines, result.notes)
                is LogRead.Ended -> LogsRead(source, result.lines, result.notes)
                is LogRead.Failed -> return failedWith(result.failure)
            }
        return filtered(asked, read)
    }

    private fun filtered(
        asked: AskedLogs,
        read: LogsRead,
    ): ToolAnswer {
        val passed =
            when (val outcome = LogFilter(asked.query).filter(read.lines)) {
                is FilterOutcome.TooExpensive -> return ToolAnswer.InvalidArguments(
                    LogcatText.tooExpensive(outcome.pattern),
                )

                is FilterOutcome.Passed -> outcome.lines
            }
        return logsAnswer(reportOf(asked.request, read, passed), setup.zone)
    }
}

private fun reportOf(
    request: LogsRequest,
    read: LogsRead,
    passed: List<LogLine>,
): LogsReport {
    val after = request.after ?: 0L
    val limit = request.limit ?: MCP_LOGS_DEFAULT_LIMIT
    val newestSeq = read.lines.maxOfOrNull { line -> line.seq } ?: 0L
    if (isRestarted(after, newestSeq, read)) {
        val restartNote = McpToolText.sourceRestarted(after)
        return LogsReport(read.source.name, read.notes + restartNote, lastLines(passed, limit), newestSeq)
    }
    val shown = lastLines(passed.filter { line -> line.seq > after }, limit)
    return LogsReport(read.source.name, read.notes, shown, maxOf(after, newestSeq))
}

private fun isRestarted(
    after: Long,
    newestSeq: Long,
    read: LogsRead,
): Boolean {
    if (after == 0L) return false
    return newestSeq < after || read.source.newCaptureNote in read.notes
}

private fun flagValuesOf(request: LogsRequest): LogcatFlagValues =
    LogcatFlagValues(
        level = LEVEL_NAMES[request.level] ?: LogLevel.TRACE,
        grep = request.grep,
        isRegex = request.regex,
        isUncaughtOnly = request.uncaught,
        tail = null,
        isFollowing = false,
        timeoutMs = null,
        isExpecting = false,
        isExpectingNone = false,
    )
