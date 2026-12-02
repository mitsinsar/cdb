package dev.cdb.cli.mcp

import dev.cdb.cli.CliText
import dev.cdb.cli.DurationText
import dev.cdb.cli.environment.EnvironmentText
import dev.cdb.cli.info.InfoText
import dev.cdb.cli.kill.DEFAULT_KILL_TIMEOUT_MS
import dev.cdb.cli.launch.DEFAULT_LAUNCH_TIMEOUT_MS
import dev.cdb.cli.launch.LaunchText
import dev.cdb.cli.logcat.LogcatText
import dev.cdb.cli.quit.DEFAULT_QUIT_TIMEOUT_MS
import dev.cdb.cli.quit.QuitText
import dev.cdb.cli.restart.RestartText
import dev.cdb.mcp.tools.cdb.ParameterName
import dev.cdb.mcp.tools.cdb.ToolTexts
import dev.cdb.protocol.request.LOGS_MAX_LIMIT

internal const val LOGS_HELP =
    "Read the app's output, logging records and uncaught exceptions: the last lines it kept, never following. " +
        "Call again with after set to the lastSeq of the previous answer to read only what is new."
private const val LIMIT_HELP =
    "Most lines to return, the last ones: 1 to $LOGS_MAX_LIMIT. Default: $MCP_LOGS_DEFAULT_LIMIT."
private const val RESTART_ENV_HELP =
    "The value of a variable the app was launched with: one per key and value."
private const val INFO_THREADS_SENTENCE =
    "With threads, also every thread's state, lock and top stack frames, which shows what a frozen UI is stuck on."
private const val AFTER_HELP = "Only lines after this sequence number, as given by lastSeq of an earlier answer."

internal val environmentParameters =
    mapOf(
        ParameterName.LOCALE to EnvironmentText.LOCALE_HELP,
        ParameterName.TIME_ZONE to EnvironmentText.TIME_ZONE_HELP,
        ParameterName.SCALE to EnvironmentText.SCALE_HELP,
    )

internal val infoTexts =
    ToolTexts(
        "${InfoText.HELP} $INFO_THREADS_SENTENCE",
        mapOf(
            ParameterName.APP to CliText.APP_OPTION_HELP,
            ParameterName.THREADS to InfoText.THREADS_HELP,
        ),
    )

internal val logsTexts =
    ToolTexts(
        LOGS_HELP,
        mapOf(
            ParameterName.APP to LogcatText.APP_HELP,
            ParameterName.LEVEL to LogcatText.LEVEL_HELP,
            ParameterName.GREP to LogcatText.GREP_HELP,
            ParameterName.REGEX to LogcatText.REGEX_HELP,
            ParameterName.UNCAUGHT to LogcatText.UNCAUGHT_HELP,
            ParameterName.LIMIT to LIMIT_HELP,
            ParameterName.AFTER to AFTER_HELP,
        ),
    )

internal val quitTexts =
    ToolTexts(
        QuitText.HELP,
        mapOf(
            ParameterName.APP to CliText.APP_OPTION_HELP,
            ParameterName.TIMEOUT_MS to QuitText.timeoutHelp(DEFAULT_QUIT_TIMEOUT_MS, McpToolText.MILLISECONDS),
        ),
    )

internal val restartTexts =
    ToolTexts(
        RestartText.HELP,
        mapOf(
            ParameterName.APP to RestartText.APP_HELP,
            ParameterName.ENV to RESTART_ENV_HELP,
            ParameterName.STOP_TIMEOUT_MS to
                RestartText.stopTimeoutHelp(DurationText.of(DEFAULT_KILL_TIMEOUT_MS), McpToolText.MILLISECONDS),
            ParameterName.TIMEOUT_MS to LaunchText.timeoutHelp(DEFAULT_LAUNCH_TIMEOUT_MS, McpToolText.MILLISECONDS),
        ) + environmentParameters,
    )
