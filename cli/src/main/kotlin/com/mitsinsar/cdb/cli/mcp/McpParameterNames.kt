package com.mitsinsar.cdb.cli.mcp

import com.mitsinsar.cdb.cli.FlagNames
import com.mitsinsar.cdb.cli.check.AssertCheckNames
import com.mitsinsar.cdb.cli.check.CheckNames
import com.mitsinsar.cdb.cli.dialog.FileDialogNames
import com.mitsinsar.cdb.cli.environment.EnvironmentNames
import com.mitsinsar.cdb.cli.gesture.DragPathNames
import com.mitsinsar.cdb.cli.gesture.ScrollFlagNames
import com.mitsinsar.cdb.cli.gesture.TapTargetNames
import com.mitsinsar.cdb.cli.input.InputTargetNames
import com.mitsinsar.cdb.cli.input.TargetWaitNames
import com.mitsinsar.cdb.cli.kill.KillNames
import com.mitsinsar.cdb.cli.launch.LaunchTargetNames
import com.mitsinsar.cdb.cli.quit.QuitNames
import com.mitsinsar.cdb.cli.record.RecordNames
import com.mitsinsar.cdb.cli.screenshot.ScreenshotModeNames
import com.mitsinsar.cdb.cli.screenshot.compare.CompareOptionNames
import com.mitsinsar.cdb.cli.selector.SelectorNames
import com.mitsinsar.cdb.cli.text.ValueExample
import com.mitsinsar.cdb.cli.text.quoted
import com.mitsinsar.cdb.cli.wait.ConditionNames
import com.mitsinsar.cdb.mcp.tools.cdb.ParameterName
import com.mitsinsar.cdb.mcp.tools.cdb.ToolName

private const val CHECKS_MCP_NAME = "the value and state parameters"
private const val RETAKE_MARKS_MCP_HINT = "call screenshot with ${ParameterName.MARKS}: true"
private const val MCP_VALUE_SEPARATOR = ": "

internal val ELEMENT_PARAMETERS =
    SelectorNames(
        quoted(ParameterName.TEXT),
        quoted(ParameterName.TAG),
        quoted(ParameterName.CONTAINS),
        quoted(ParameterName.INDEX),
        quoted(ParameterName.ROLE),
        quoted(ParameterName.REGEX),
    )

internal val MCP_CHECK_PARAMETERS =
    CheckNames(
        value = quoted(ParameterName.VALUE),
        valueContains = quoted(ParameterName.VALUE_CONTAINS),
        valueRegex = quoted(ParameterName.VALUE_REGEX),
        enabled = quoted(ParameterName.ENABLED),
        disabled = quoted(ParameterName.DISABLED),
        focused = quoted(ParameterName.FOCUSED),
        checked = quoted(ParameterName.CHECKED),
        unchecked = quoted(ParameterName.UNCHECKED),
        selected = quoted(ParameterName.SELECTED),
        gone = quoted(ParameterName.GONE),
    )

internal val ASSERT_PARAMETERS = AssertCheckNames(MCP_CHECK_PARAMETERS, ELEMENT_PARAMETERS.index)

internal val TAP_PARAMETERS = TapTargetNames(ELEMENT_PARAMETERS, quoted(ParameterName.AT), quoted(ParameterName.MARK))

internal val PARAMETER_EXAMPLE = ValueExample { name, value -> "$name: ${quoted(value)}" }

internal val MCP_SCREENSHOT_NAMES =
    ScreenshotModeNames(
        window = quoted(ParameterName.WINDOW),
        marks = quoted(ParameterName.MARKS),
        compare = quoted(ParameterName.COMPARE),
        allWindows = quoted(ParameterName.ALL_WINDOWS),
        compareOptions =
            CompareOptionNames(
                output = quoted(ParameterName.OUTPUT),
                saveBaseline = McpCompareText.SAVE_BASELINE,
                example = PARAMETER_EXAMPLE,
                diff = quoted(ParameterName.DIFF),
                threshold = quoted(ParameterName.THRESHOLD),
                tolerance = quoted(ParameterName.TOLERANCE),
                mask = quoted(ParameterName.MASKS),
                maskTag = quoted(ParameterName.MASK_TAGS),
            ),
    )

internal val MCP_RECORD_NAMES =
    RecordNames(
        output = quoted(ParameterName.OUTPUT),
        frames = quoted(ParameterName.FRAMES),
        fps = quoted(ParameterName.FPS),
        timeout = quoted(ParameterName.TIMEOUT_MS),
        example = PARAMETER_EXAMPLE,
    )

internal val ELEMENT_MARK_PARAMETERS = InputTargetNames(ELEMENT_PARAMETERS, quoted(ParameterName.MARK))

internal val INTO_PARAMETERS =
    SelectorNames(
        quoted(ParameterName.INTO),
        quoted(ParameterName.INTO_TAG),
        quoted(ParameterName.CONTAINS),
        quoted(ParameterName.INDEX),
        quoted(ParameterName.ROLE),
        quoted(ParameterName.REGEX),
    )

internal val INTO_TARGET_PARAMETERS = InputTargetNames(INTO_PARAMETERS, quoted(ParameterName.INTO_MARK))

internal val ON_TARGET_PARAMETERS =
    InputTargetNames(
        SelectorNames(
            quoted(ParameterName.ON),
            quoted(ParameterName.ON_TAG),
            quoted(ParameterName.CONTAINS),
            quoted(ParameterName.INDEX),
            quoted(ParameterName.ROLE),
            quoted(ParameterName.REGEX),
        ),
        quoted(ParameterName.ON_MARK),
    )

internal val WAIT_PARAMETERS =
    ConditionNames(
        ELEMENT_PARAMETERS,
        quoted(ParameterName.GONE),
        quoted(ParameterName.CHANGES),
        quoted(ParameterName.IDLE),
        MCP_CHECK_PARAMETERS,
        quoted(ParameterName.MARK),
    )

internal val MCP_ENVIRONMENT_NAMES =
    EnvironmentNames(
        locale = quoted(ParameterName.LOCALE),
        timeZone = quoted(ParameterName.TIME_ZONE),
        scale = quoted(ParameterName.SCALE),
        jvmArg = "a ${quoted(ParameterName.JVM_ARGS)} entry",
        valueSeparator = MCP_VALUE_SEPARATOR,
    )

internal val LAUNCH_PARAMETERS =
    LaunchTargetNames(
        jar = quoted(ParameterName.JAR),
        classpath = quoted(ParameterName.CLASSPATH),
        main = quoted(ParameterName.MAIN),
        command = quoted(ParameterName.COMMAND),
        bundle = quoted(ParameterName.BUNDLE),
        args = quoted(ParameterName.ARGS),
        java = null,
        env = quoted(ParameterName.ENV),
        gradle = quoted(ParameterName.GRADLE),
        task = quoted(ParameterName.TASK),
        gradleArgs = quoted(ParameterName.GRADLE_ARGS),
        ownRuntime = quoted(ParameterName.OWN_RUNTIME),
        copy = quoted(ParameterName.COPY),
        jvmArg = quoted(ParameterName.JVM_ARGS),
        dataDir = quoted(ParameterName.DATA_DIR),
        inject = null,
        environment = MCP_ENVIRONMENT_NAMES,
    )

internal val MCP_QUIT_NAMES =
    QuitNames(
        kill = "the ${ToolName.KILL} tool",
        force = "${ToolName.QUIT} with ${quoted(ParameterName.FORCE)}",
        dump = "the ${ToolName.DUMP} tool",
        target = { pid -> " for ${quoted(ParameterName.APP)}: ${quoted(pid.toString())}" },
    )

internal val KILL_PARAMETERS =
    KillNames(
        app = quoted(ParameterName.APP),
        all = quoted(ParameterName.ALL),
        timeout = quoted(ParameterName.TIMEOUT_MS),
        force = quoted(ParameterName.FORCE),
        noForce = quoted(ParameterName.NO_FORCE),
    )

internal val SCROLL_PARAMETERS =
    ScrollFlagNames(
        until =
            SelectorNames(
                quoted(ParameterName.UNTIL),
                quoted(ParameterName.UNTIL_TAG),
                quoted(ParameterName.CONTAINS),
                quoted(ParameterName.INDEX),
                quoted(ParameterName.ROLE),
                quoted(ParameterName.REGEX),
            ),
        to =
            SelectorNames(
                quoted(ParameterName.TO),
                quoted(ParameterName.TO_TAG),
                quoted(ParameterName.CONTAINS),
                quoted(ParameterName.TO_INDEX),
                quoted(ParameterName.ROLE),
                quoted(ParameterName.REGEX),
            ),
        direction = quoted(ParameterName.DIRECTION),
        container =
            SelectorNames(
                quoted(ParameterName.IN),
                quoted(ParameterName.IN_TAG),
                quoted(ParameterName.IN_CONTAINS),
                quoted(ParameterName.IN_INDEX),
                quoted(ParameterName.IN_ROLE),
                quoted(ParameterName.IN_REGEX),
            ),
        at = quoted(ParameterName.AT),
        steps = quoted(ParameterName.STEPS),
        maxSteps = quoted(ParameterName.MAX_STEPS),
        timeout = quoted(ParameterName.TIMEOUT_MS),
    )

internal val DRAG_PATH_PARAMETERS = DragPathNames(quoted(ParameterName.STEPS), quoted(ParameterName.VIA))

internal val DRAG_END_PARAMETERS =
    TapTargetNames(
        SelectorNames(
            quoted(ParameterName.TO),
            quoted(ParameterName.TO_TAG),
            quoted(ParameterName.TO_CONTAINS),
            quoted(ParameterName.TO_INDEX),
            quoted(ParameterName.TO_ROLE),
            quoted(ParameterName.TO_REGEX),
        ),
        quoted(ParameterName.TO_AT),
        quoted(ParameterName.TO_MARK),
    )

internal val SCROLL_CONTAINER_PARAMETERS = InputTargetNames(SCROLL_PARAMETERS.container, quoted(ParameterName.IN_MARK))

internal val SCROLL_TO_PARAMETERS = InputTargetNames(SCROLL_PARAMETERS.to, quoted(ParameterName.TO_MARK))

internal val TARGET_WAIT_PARAMETER = quoted(ParameterName.WAIT_MS)

internal val INTO_WAIT_PARAMETERS = TargetWaitNames(TARGET_WAIT_PARAMETER, INTO_TARGET_PARAMETERS)

internal val ON_WAIT_PARAMETERS = TargetWaitNames(TARGET_WAIT_PARAMETER, ON_TARGET_PARAMETERS)

internal val SCROLL_WAIT_PARAMETERS =
    TargetWaitNames(TARGET_WAIT_PARAMETER, SCROLL_CONTAINER_PARAMETERS, listOf(SCROLL_TO_PARAMETERS))

internal val DRAG_END_ELEMENT_PARAMETERS = InputTargetNames(DRAG_END_PARAMETERS.selector, quoted(ParameterName.TO_MARK))

internal val MCP_FILE_DIALOG_NAMES = FileDialogNames(ToolName.DIALOG_CHOOSE, ToolName.DIALOG_CANCEL)

internal val MCP_PARAMETER_NAMES =
    FlagNames(
        element = TAP_PARAMETERS.selector.index,
        container = SCROLL_PARAMETERS.container.index,
        dragTo = DRAG_END_PARAMETERS.selector.index,
        role = TAP_PARAMETERS.selector.role,
        regex = TAP_PARAMETERS.selector.regex,
        checks = CHECKS_MCP_NAME,
        mark = quoted(ParameterName.MARK),
        screenshotTree = quoted(ParameterName.MARKS),
        retakeMarks = RETAKE_MARKS_MCP_HINT,
        window = quoted(ParameterName.WINDOW),
        clearField = "${quoted(ParameterName.CLEAR)} with an empty ${quoted(ParameterName.TEXT)}",
        via = quoted(ParameterName.VIA),
        scrollUntil = "the ${ToolName.SCROLL} tool with ${quoted(ParameterName.UNTIL)}",
        scrollTo = "the ${ToolName.SCROLL} tool with ${quoted(ParameterName.TO)}",
        fileDialog = MCP_FILE_DIALOG_NAMES,
    )
