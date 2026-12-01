package dev.cdb.cli.mcp

import dev.cdb.cli.discovery.AppDirectory
import dev.cdb.cli.discovery.RunningApps
import dev.cdb.cli.discovery.readRunningApps
import dev.cdb.cli.logcat.AgentLogReader
import dev.cdb.cli.logcat.AgentLogSender
import dev.cdb.cli.logcat.FilterOutcome
import dev.cdb.cli.logcat.LEVEL_NAMES
import dev.cdb.cli.logcat.LaunchLogReader
import dev.cdb.cli.logcat.LogFilter
import dev.cdb.cli.logcat.LogLine
import dev.cdb.cli.logcat.LogQuery
import dev.cdb.cli.logcat.LogRead
import dev.cdb.cli.logcat.LogReader
import dev.cdb.cli.logcat.LogSourceChoice
import dev.cdb.cli.logcat.LogcatChoice
import dev.cdb.cli.logcat.LogcatFlagValues
import dev.cdb.cli.logcat.LogcatNoteText
import dev.cdb.cli.logcat.LogcatSetup
import dev.cdb.cli.logcat.LogcatText
import dev.cdb.cli.logcat.SourceInputs
import dev.cdb.cli.logcat.chooseLogSource
import dev.cdb.cli.logcat.chooseLogcat
import dev.cdb.cli.logcat.lastLines
import dev.cdb.cli.selection.appsUnreadable
import dev.cdb.mcp.tools.cdb.LogsRequest
import dev.cdb.mcp.tools.cdb.ToolAnswer
import dev.cdb.protocol.response.LogLevel
import java.nio.file.Files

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
        when (val source = chooseSource(asked.request.app)) {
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

    private fun chooseSource(app: String?): LogSourceChoice {
        val running =
            when (val apps = readRunningApps(directory)) {
                is RunningApps.Listed -> apps.apps
                is RunningApps.Unreadable -> return LogSourceChoice.Failed(appsUnreadable(apps))
            }
        return chooseLogSource(SourceInputs(running, setup.records.list(), app, directory.home, Files::exists))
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
    )
