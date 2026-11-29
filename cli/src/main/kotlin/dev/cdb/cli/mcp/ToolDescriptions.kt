package dev.cdb.cli.mcp

import dev.cdb.cli.CliText
import dev.cdb.cli.InputText
import dev.cdb.cli.KillText
import dev.cdb.cli.ScreenshotText
import dev.cdb.cli.TapText
import dev.cdb.cli.WaitText
import dev.cdb.cli.kill.DEFAULT_KILL_TIMEOUT_MS
import dev.cdb.cli.launch.DEFAULT_LAUNCH_TIMEOUT_MS
import dev.cdb.cli.launch.LaunchText
import dev.cdb.cli.selector.SelectorText
import dev.cdb.cli.wait.DEFAULT_WAIT_POLL_MS
import dev.cdb.cli.wait.DEFAULT_WAIT_QUIET_FOR_MS
import dev.cdb.cli.wait.DEFAULT_WAIT_TIMEOUT_MS
import dev.cdb.mcp.tools.cdb.ParameterName
import dev.cdb.mcp.tools.cdb.ToolName
import dev.cdb.mcp.tools.cdb.ToolTexts

private val appParameters =
    mapOf(ParameterName.APP to CliText.APP_OPTION_HELP, ParameterName.WINDOW to CliText.WINDOW_OPTION_HELP)

private val selectorParameters =
    mapOf(
        ParameterName.CONTAINS to SelectorText.CONTAINS_OPTION_HELP,
        ParameterName.INDEX to SelectorText.INDEX_OPTION_HELP,
    )

private val descriptions: Map<String, ToolTexts> =
    mapOf(
        ToolName.DEVICES to ToolTexts(CliText.DEVICES_HELP, emptyMap()),
        ToolName.LAUNCH to ToolTexts(LaunchText.HELP, launchParameters()),
        ToolName.KILL to ToolTexts(KillText.HELP, killParameters()),
        ToolName.DUMP to ToolTexts(CliText.DUMP_HELP, dumpParameters()),
        ToolName.TAP to ToolTexts(TapText.HELP, tapParameters()),
        ToolName.TYPE to ToolTexts(InputText.TYPE_HELP, typeParameters()),
        ToolName.KEY to ToolTexts(InputText.KEY_HELP, keyParameters()),
        ToolName.WAIT to ToolTexts(WaitText.HELP, waitParameters()),
        ToolName.SCREENSHOT to ToolTexts(McpToolText.SCREENSHOT_HELP, screenshotParameters()),
    )

internal fun describeTool(tool: String): ToolTexts = descriptions[tool] ?: error("No description of the tool \"$tool\"")

private fun launchParameters(): Map<String, String> =
    mapOf(
        ParameterName.JAR to LaunchText.JAR_HELP,
        ParameterName.CLASSPATH to LaunchText.CLASSPATH_HELP,
        ParameterName.MAIN to LaunchText.MAIN_HELP,
        ParameterName.COMMAND to McpToolText.COMMAND_HELP,
        ParameterName.ARGS to LaunchText.ARG_MEANING,
        ParameterName.JVM_ARGS to LaunchText.JVM_ARG_MEANING,
        ParameterName.ENV to McpToolText.ENV_HELP,
        ParameterName.CWD to McpToolText.CWD_HELP,
        ParameterName.NAME to LaunchText.NAME_HELP,
        ParameterName.DATA_DIR to LaunchText.DATA_DIR_HELP,
        ParameterName.UNTIL to LaunchText.UNTIL_HELP,
        ParameterName.TIMEOUT_MS to LaunchText.timeoutHelp(DEFAULT_LAUNCH_TIMEOUT_MS, McpToolText.MILLISECONDS),
        ParameterName.KEEP_ON_FAILURE to LaunchText.KEEP_ON_FAILURE_HELP,
    )

private fun killParameters(): Map<String, String> =
    mapOf(
        ParameterName.APP to CliText.APP_OPTION_HELP,
        ParameterName.ALL to KillText.ALL_HELP,
        ParameterName.TIMEOUT_MS to KillText.timeoutHelp(DEFAULT_KILL_TIMEOUT_MS, McpToolText.MILLISECONDS),
        ParameterName.FORCE to KillText.FORCE_HELP,
        ParameterName.NO_FORCE to KillText.NO_FORCE_HELP,
    )

private fun dumpParameters(): Map<String, String> =
    appParameters +
        mapOf(
            ParameterName.FILTER to CliText.FILTER_OPTION_HELP,
            ParameterName.MAX_DEPTH to McpToolText.MAX_DEPTH_HELP,
        )

private fun tapParameters(): Map<String, String> =
    appParameters + selectorParameters +
        mapOf(
            ParameterName.TEXT to TapText.TEXT_HELP,
            ParameterName.TAG to TapText.TAG_OPTION_HELP,
            ParameterName.AT to McpToolText.AT_HELP,
        )

private fun typeParameters(): Map<String, String> =
    appParameters + selectorParameters +
        mapOf(
            ParameterName.TEXT to McpToolText.TYPED_TEXT_HELP,
            ParameterName.INTO to InputText.INTO_OPTION_HELP,
            ParameterName.INTO_TAG to InputText.INTO_TAG_OPTION_HELP,
            ParameterName.CLEAR to InputText.CLEAR_OPTION_HELP,
        )

private fun keyParameters(): Map<String, String> =
    appParameters + selectorParameters +
        mapOf(
            ParameterName.KEYS to InputText.KEYS_HELP,
            ParameterName.ON to InputText.ON_OPTION_HELP,
            ParameterName.ON_TAG to InputText.ON_TAG_OPTION_HELP,
        )

private fun waitParameters(): Map<String, String> =
    appParameters +
        mapOf(
            ParameterName.TEXT to WaitText.TEXT_HELP,
            ParameterName.TAG to WaitText.TAG_OPTION_HELP,
            ParameterName.CONTAINS to SelectorText.CONTAINS_OPTION_HELP,
            ParameterName.INDEX to WaitText.INDEX_OPTION_HELP,
            ParameterName.GONE to WaitText.GONE_OPTION_HELP,
            ParameterName.CHANGES to WaitText.CHANGES_OPTION_HELP,
            ParameterName.IDLE to WaitText.IDLE_OPTION_HELP,
            ParameterName.TIMEOUT_MS to WaitText.timeoutHelp(DEFAULT_WAIT_TIMEOUT_MS, McpToolText.MILLISECONDS),
            ParameterName.POLL_MS to WaitText.pollHelp(DEFAULT_WAIT_POLL_MS, McpToolText.MILLISECONDS),
            ParameterName.QUIET_FOR_MS to WaitText.quietForHelp(DEFAULT_WAIT_QUIET_FOR_MS, McpToolText.MILLISECONDS),
        )

private fun screenshotParameters(): Map<String, String> =
    mapOf(ParameterName.APP to CliText.APP_OPTION_HELP, ParameterName.WINDOW to ScreenshotText.WINDOW_OPTION_HELP)
