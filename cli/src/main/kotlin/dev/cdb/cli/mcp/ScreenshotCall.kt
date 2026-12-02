package dev.cdb.cli.mcp

import dev.cdb.cli.CommandRunner
import dev.cdb.cli.ScreenshotText
import dev.cdb.cli.check.chooseElementDraft
import dev.cdb.cli.check.isElementGiven
import dev.cdb.cli.marks.MarkStore
import dev.cdb.cli.screenshot.AllWindowsFlags
import dev.cdb.cli.screenshot.ScreenshotMode
import dev.cdb.cli.screenshot.ScreenshotModeFlags
import dev.cdb.cli.screenshot.chooseScreenshotMode
import dev.cdb.cli.screenshot.compare.CompareFlagValues
import dev.cdb.cli.selector.ElementSelector
import dev.cdb.mcp.tools.cdb.ScreenshotRequest
import dev.cdb.mcp.tools.cdb.ToolAnswer
import dev.cdb.protocol.response.CommandResult
import java.nio.file.Path
import java.util.Base64

internal fun takeScreenshot(
    request: ScreenshotRequest,
    runner: CommandRunner,
    marks: MarkStore,
): ToolAnswer {
    val compare =
        when (val read = compareParametersOf(request)) {
            is CompareParameters.Invalid -> return ToolAnswer.InvalidArguments(read.problem)
            is CompareParameters.Read -> read.flags
        }
    val shooter = Shooter(runner, marks)
    return when (val mode = chooseScreenshotMode(modeFlagsOf(request, compare), MCP_SCREENSHOT_NAMES)) {
        is ScreenshotMode.Invalid -> ToolAnswer.InvalidArguments(mode.problem)
        ScreenshotMode.Plain -> windowAnswer(request, runner)
        ScreenshotMode.Marked -> numberedAnswer(request, shooter)
        is ScreenshotMode.OneElement -> elementAnswer(request, mode.target, shooter)
        ScreenshotMode.AllWindows -> allWindowsAnswer(request.app, outputOf(request), runner)
        is ScreenshotMode.Compared -> comparedAnswer(request, mode.settings, runner)
    }
}

private fun modeFlagsOf(
    request: ScreenshotRequest,
    compare: CompareFlagValues,
): ScreenshotModeFlags {
    val selector = selectorOf(request)
    val element = chooseElementDraft(selector, request.mark, ELEMENT_MARK_PARAMETERS)
    val allWindows = AllWindowsFlags(request.allWindows, request.window != null)
    return ScreenshotModeFlags(
        request.marks,
        compare,
        element.takeIf {
            isElementGiven(selector, request.mark)
        },
        allWindows,
    )
}

private fun selectorOf(request: ScreenshotRequest): ElementSelector =
    ElementSelector(request.text, request.contains, request.regex, request.tag, request.role, request.index)

internal fun outputOf(request: ScreenshotRequest): Path? = request.output?.let(Path::of)

internal fun base64Of(png: ByteArray): String = Base64.getEncoder().encodeToString(png)

internal fun capturedText(result: CommandResult.ScreenshotResult): String =
    ScreenshotText.captured(result.width, result.height, result.scale)
