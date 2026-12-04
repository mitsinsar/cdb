package com.mitsinsar.cdb.cli.mcp

import com.mitsinsar.cdb.cli.AssertText
import com.mitsinsar.cdb.cli.CliText
import com.mitsinsar.cdb.cli.ClipboardText
import com.mitsinsar.cdb.cli.DragText
import com.mitsinsar.cdb.cli.FindText
import com.mitsinsar.cdb.cli.GestureText
import com.mitsinsar.cdb.cli.InputText
import com.mitsinsar.cdb.cli.KillText
import com.mitsinsar.cdb.cli.PasteText
import com.mitsinsar.cdb.cli.ScreenshotText
import com.mitsinsar.cdb.cli.ScrollText
import com.mitsinsar.cdb.cli.TapText
import com.mitsinsar.cdb.cli.TargetWaitText
import com.mitsinsar.cdb.cli.WaitText
import com.mitsinsar.cdb.cli.accessibility.AccessibilityText
import com.mitsinsar.cdb.cli.attach.AttachText
import com.mitsinsar.cdb.cli.attach.DEFAULT_ATTACH_TIMEOUT_MS
import com.mitsinsar.cdb.cli.gesture.DOUBLE_TAP_KIND
import com.mitsinsar.cdb.cli.gesture.HOVER_KIND
import com.mitsinsar.cdb.cli.gesture.RIGHT_CLICK_KIND
import com.mitsinsar.cdb.cli.gesture.TAP_KIND
import com.mitsinsar.cdb.cli.kill.DEFAULT_KILL_TIMEOUT_MS
import com.mitsinsar.cdb.cli.launch.LaunchTargetText
import com.mitsinsar.cdb.cli.launch.LaunchText
import com.mitsinsar.cdb.cli.selector.SelectorText
import com.mitsinsar.cdb.cli.wait.waitIndexHelp
import com.mitsinsar.cdb.client.wait.DEFAULT_WAIT_QUIET_FOR_MS
import com.mitsinsar.cdb.client.wait.DEFAULT_WAIT_TIMEOUT_MS
import com.mitsinsar.cdb.mcp.tools.cdb.ParameterName
import com.mitsinsar.cdb.mcp.tools.cdb.ToolName
import com.mitsinsar.cdb.mcp.tools.cdb.ToolTexts
import com.mitsinsar.cdb.protocol.request.DEFAULT_TARGET_WAIT_MS
import com.mitsinsar.cdb.protocol.request.DEFAULT_WAIT_POLL_MS
import com.mitsinsar.cdb.protocol.request.TARGET_WAIT_MAX_MS

internal val appParameters =
    mapOf(ParameterName.APP to CliText.APP_OPTION_HELP, ParameterName.WINDOW to CliText.WINDOW_OPTION_HELP)

internal val targetWaitParameters =
    mapOf(
        ParameterName.WAIT_MS to
            TargetWaitText.parameterHelp(DEFAULT_TARGET_WAIT_MS, TARGET_WAIT_MAX_MS, McpToolText.MILLISECONDS),
    )

internal val selectorParameters =
    mapOf(
        ParameterName.CONTAINS to SelectorText.CONTAINS_OPTION_HELP,
        ParameterName.INDEX to SelectorText.INDEX_OPTION_HELP,
        ParameterName.ROLE to SelectorText.ROLE_OPTION_HELP,
        ParameterName.REGEX to SelectorText.REGEX_OPTION_HELP,
    )

private val descriptions: Map<String, ToolTexts> =
    mapOf(
        ToolName.DEVICES to ToolTexts(CliText.DEVICES_HELP, emptyMap()),
        ToolName.INFO to infoTexts,
        ToolName.LAUNCH to ToolTexts(LaunchText.HELP, launchParameters()),
        ToolName.ATTACH to ToolTexts(AttachText.HELP, attachParameters()),
        ToolName.KILL to ToolTexts(KillText.HELP, killParameters()),
        ToolName.LOGS to logsTexts,
        ToolName.QUIT to quitTexts,
        ToolName.RESTART to restartTexts,
        ToolName.DUMP to ToolTexts(CliText.DUMP_HELP, dumpParameters()),
        ToolName.TAP to ToolTexts(TapText.HELP, tapParameters()),
        ToolName.DOUBLE_TAP to ToolTexts(DOUBLE_TAP_KIND.help, pointerGestureParameters(DOUBLE_TAP_KIND)),
        ToolName.RIGHT_CLICK to ToolTexts(RIGHT_CLICK_KIND.help, pointerGestureParameters(RIGHT_CLICK_KIND)),
        ToolName.HOVER to ToolTexts(HOVER_KIND.help, pointerGestureParameters(HOVER_KIND)),
        ToolName.LONG_PRESS to ToolTexts(GestureText.LONG_PRESS_HELP, longPressParameters()),
        ToolName.SCROLL to ToolTexts(ScrollText.HELP, scrollParameters()),
        ToolName.DRAG to ToolTexts(DragText.HELP, dragParameters()),
        ToolName.TYPE to ToolTexts(InputText.TYPE_HELP, typeParameters()),
        ToolName.KEY to ToolTexts(InputText.KEY_HELP, keyParameters()),
        ToolName.WAIT to ToolTexts(WaitText.HELP, waitParameters()),
        ToolName.FIND to ToolTexts(FindText.HELP, findParameters()),
        ToolName.ASSERT to ToolTexts(AssertText.HELP, assertParameters()),
        ToolName.ACCESSIBILITY to ToolTexts(AccessibilityText.HELP, accessibilityParameters()),
        ToolName.STATE to stateTexts,
        ToolName.OPEN to openTexts,
        ToolName.SCREENSHOT to ToolTexts(McpToolText.SCREENSHOT_HELP, screenshotParameters()),
        ToolName.RECORD to recordTexts,
        ToolName.CLIPBOARD_GET to ToolTexts(ClipboardText.GET_HELP, clipboardGetParameters()),
        ToolName.CLIPBOARD_SET to ToolTexts(ClipboardText.SET_HELP, clipboardSetParameters()),
        ToolName.PASTE to ToolTexts(PasteText.HELP, pasteParameters()),
        ToolName.WINDOWS to windowsTexts,
        ToolName.WINDOW to windowTexts,
        ToolName.DIALOG_CHOOSE to dialogChooseTexts,
        ToolName.DIALOG_CANCEL to dialogCancelTexts,
    )

internal fun describeTool(tool: String): ToolTexts = descriptions[tool] ?: error("No description of the tool \"$tool\"")

private fun launchParameters(): Map<String, String> =
    mapOf(
        ParameterName.JAR to LaunchText.JAR_HELP,
        ParameterName.CLASSPATH to LaunchText.CLASSPATH_HELP,
        ParameterName.MAIN to LaunchText.MAIN_HELP,
        ParameterName.COMMAND to McpToolText.COMMAND_HELP,
        ParameterName.BUNDLE to LaunchText.BUNDLE_MEANING,
        ParameterName.ARGS to LaunchTargetText.argMeaning(LAUNCH_PARAMETERS),
        ParameterName.GRADLE to LaunchText.GRADLE_MEANING,
        ParameterName.TASK to LaunchTargetText.taskMeaning(LAUNCH_PARAMETERS),
        ParameterName.GRADLE_ARGS to LaunchTargetText.gradleArgMeaning(LAUNCH_PARAMETERS),
        ParameterName.JVM_ARGS to LaunchText.JVM_ARG_MEANING,
        ParameterName.ENV to McpToolText.ENV_HELP,
        ParameterName.CWD to McpToolText.CWD_HELP,
        ParameterName.NAME to LaunchText.NAME_HELP,
        ParameterName.DATA_DIR to LaunchText.DATA_DIR_HELP,
        ParameterName.UNTIL to LaunchText.UNTIL_HELP,
        ParameterName.TIMEOUT_MS to LaunchTargetText.timeoutHelp(McpToolText.MILLISECONDS, LAUNCH_PARAMETERS),
        ParameterName.KEEP_ON_FAILURE to LaunchText.KEEP_ON_FAILURE_HELP,
        ParameterName.OWN_RUNTIME to LaunchText.OWN_RUNTIME_HELP,
        ParameterName.COPY to LaunchText.COPY_HELP,
    ) + environmentParameters

private fun attachParameters(): Map<String, String> =
    mapOf(
        ParameterName.APP to AttachText.APP_HELP,
        ParameterName.NAME to AttachText.NAME_HELP,
        ParameterName.TIMEOUT_MS to AttachText.timeoutHelp(DEFAULT_ATTACH_TIMEOUT_MS, McpToolText.MILLISECONDS),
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
    appParameters + selectorParameters + targetWaitParameters +
        mapOf(
            ParameterName.TEXT to GestureText.textHelp(TAP_KIND.name, ParameterName.CONTAINS),
            ParameterName.TAG to TapText.TAG_OPTION_HELP,
            ParameterName.AT to McpToolText.AT_HELP,
            ParameterName.MARK to McpMarkText.markParameterHelp(TAP_KIND.name),
        )

private fun typeParameters(): Map<String, String> =
    appParameters + selectorParameters + targetWaitParameters +
        mapOf(
            ParameterName.TEXT to McpToolText.TYPED_TEXT_HELP,
            ParameterName.INTO to InputText.intoHelp(ParameterName.CONTAINS),
            ParameterName.INTO_TAG to InputText.INTO_TAG_OPTION_HELP,
            ParameterName.CLEAR to InputText.CLEAR_OPTION_HELP,
            ParameterName.INTO_MARK to McpMarkText.markParameterHelp("tap before typing"),
        )

private fun keyParameters(): Map<String, String> =
    appParameters + selectorParameters + targetWaitParameters +
        mapOf(
            ParameterName.KEYS to InputText.KEYS_HELP,
            ParameterName.ON to InputText.onHelp(ParameterName.CONTAINS),
            ParameterName.ON_TAG to InputText.ON_TAG_OPTION_HELP,
            ParameterName.ON_MARK to McpMarkText.markParameterHelp("tap before pressing"),
        )

private fun waitParameters(): Map<String, String> =
    appParameters +
        mapOf(
            ParameterName.TEXT to GestureText.textHelp(WaitText.ELEMENT_VERB, ParameterName.CONTAINS),
            ParameterName.TAG to WaitText.TAG_OPTION_HELP,
            ParameterName.CONTAINS to SelectorText.CONTAINS_OPTION_HELP,
            ParameterName.INDEX to waitIndexHelp(ParameterName.CHANGES, ParameterName.GONE),
            ParameterName.ROLE to SelectorText.ROLE_OPTION_HELP,
            ParameterName.REGEX to SelectorText.REGEX_OPTION_HELP,
            ParameterName.GONE to WaitText.GONE_OPTION_HELP,
            ParameterName.CHANGES to WaitText.CHANGES_OPTION_HELP,
            ParameterName.IDLE to WaitText.IDLE_OPTION_HELP,
            ParameterName.MARK to McpMarkText.markParameterHelp(WaitText.ELEMENT_VERB),
            ParameterName.TIMEOUT_MS to WaitText.timeoutHelp(DEFAULT_WAIT_TIMEOUT_MS, McpToolText.MILLISECONDS),
            ParameterName.POLL_MS to WaitText.pollHelp(DEFAULT_WAIT_POLL_MS, McpToolText.MILLISECONDS),
            ParameterName.QUIET_FOR_MS to WaitText.quietForHelp(DEFAULT_WAIT_QUIET_FOR_MS, McpToolText.MILLISECONDS),
        ) + checkParameters

private fun screenshotParameters(): Map<String, String> =
    mapOf(
        ParameterName.APP to CliText.APP_OPTION_HELP,
        ParameterName.WINDOW to ScreenshotText.WINDOW_OPTION_HELP,
        ParameterName.MARKS to McpMarkText.MARKS_HELP,
        ParameterName.TEXT to ScreenshotText.textHelp(ParameterName.CONTAINS),
        ParameterName.TAG to ScreenshotText.TAG_HELP,
        ParameterName.CONTAINS to SelectorText.CONTAINS_OPTION_HELP,
        ParameterName.INDEX to ScreenshotText.INDEX_HELP,
        ParameterName.ROLE to SelectorText.ROLE_OPTION_HELP,
        ParameterName.REGEX to SelectorText.REGEX_OPTION_HELP,
        ParameterName.MARK to McpMarkText.markParameterHelp(ScreenshotText.ELEMENT_VERB),
        ParameterName.ALL_WINDOWS to McpToolText.ALL_WINDOWS_HELP,
    ) + compareParameters()
