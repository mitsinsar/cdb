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
            is LogSourceChoice.LaunchLog -> answer(asked, LAUNCH_LOG_SOURCE, LaunchLogReader(source, setup.isAlive))
            is LogSourceChoice.Agent -> answer(asked, AGENT_SOURCE, agentReaderOf(source))
        }

    private fun agentReaderOf(source: LogSourceChoice.Agent): LogReader =
        AgentLogReader(source.app, AgentLogSender(setup.runner, source.app)::send, setup.awaitExit)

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
        sourceName: String,
        reader: LogReader,
    ): ToolAnswer {
        val read =
            when (val result = reader.readNew()) {
                is LogRead.Lines -> LogsRead(sourceName, result.lines, result.notes)
                is LogRead.Ended -> LogsRead(sourceName, result.lines, result.notes)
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
    val shown = lastLines(passed.filter { line -> line.seq > after }, limit)
    val lastSeq = maxOf(after, read.lines.maxOfOrNull { line -> line.seq } ?: 0L)
    return LogsReport(read.sourceName, read.notes, shown, lastSeq)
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
