package dev.cdb.cli.mcp

import dev.cdb.cli.AppAnswer
import dev.cdb.cli.CommandRunner
import dev.cdb.cli.ScreenshotText
import dev.cdb.cli.check.chooseElementDraft
import dev.cdb.cli.check.isElementGiven
import dev.cdb.cli.marks.MarkListPrinter
import dev.cdb.cli.marks.MarkStore
import dev.cdb.cli.marks.TargetDraft
import dev.cdb.cli.screenshot.AllWindowsFlags
import dev.cdb.cli.screenshot.MarkedShot
import dev.cdb.cli.screenshot.ScreenshotMode
import dev.cdb.cli.screenshot.ScreenshotModeFlags
import dev.cdb.cli.screenshot.ShotWindow
import dev.cdb.cli.screenshot.chooseScreenshotMode
import dev.cdb.cli.screenshot.compare.CompareFlagValues
import dev.cdb.cli.screenshot.decodePng
import dev.cdb.cli.screenshot.element.ElementShotRequest
import dev.cdb.cli.screenshot.invalidImage
import dev.cdb.cli.screenshot.markScreenshot
import dev.cdb.cli.screenshot.numberedScreenshotJson
import dev.cdb.cli.screenshot.saveMarks
import dev.cdb.cli.screenshot.screenCaptureNotes
import dev.cdb.cli.screenshot.screenshotJson
import dev.cdb.cli.selector.ElementSelector
import dev.cdb.cli.typedOutcomeOf
import dev.cdb.mcp.tools.cdb.ScreenshotRequest
import dev.cdb.mcp.tools.cdb.ToolAnswer
import dev.cdb.protocol.request.Command
import dev.cdb.protocol.response.CommandResult
import java.util.Base64

private val NO_COMPARE = CompareFlagValues(null, null, null, null, emptyList(), emptyList())

internal fun takeScreenshot(
    request: ScreenshotRequest,
    runner: CommandRunner,
    marks: MarkStore,
): ToolAnswer =
    when (val mode = chooseScreenshotMode(modeFlagsOf(request), MCP_SCREENSHOT_NAMES)) {
        is ScreenshotMode.Invalid -> ToolAnswer.InvalidArguments(mode.problem)
        ScreenshotMode.Plain -> windowAnswer(request, runner)
        ScreenshotMode.Marked -> numberedAnswer(request, runner, marks)
        is ScreenshotMode.OneElement -> elementAnswer(elementRequestOf(request, mode.target), runner, marks)
        ScreenshotMode.AllWindows -> allWindowsAnswer(request.app, runner)
        is ScreenshotMode.Compared -> ToolAnswer.InvalidArguments(McpToolText.NO_COMPARE)
    }

private fun modeFlagsOf(request: ScreenshotRequest): ScreenshotModeFlags {
    val selector = selectorOf(request)
    val element = chooseElementDraft(selector, request.mark, ELEMENT_MARK_PARAMETERS)
    val allWindows = AllWindowsFlags(request.allWindows, request.window != null)
    return ScreenshotModeFlags(
        request.marks,
        NO_COMPARE,
        element.takeIf {
            isElementGiven(selector, request.mark)
        },
        allWindows,
    )
}

private fun selectorOf(request: ScreenshotRequest): ElementSelector =
    ElementSelector(request.text, request.contains, request.regex, request.tag, request.role, request.index)

private fun elementRequestOf(
    request: ScreenshotRequest,
    target: TargetDraft,
): ElementShotRequest =
    ElementShotRequest(ShotWindow(request.app, windowOf(request.window)), target, MCP_PARAMETER_NAMES)

private fun windowAnswer(
    request: ScreenshotRequest,
    runner: CommandRunner,
): ToolAnswer {
    val command = Command.Screenshot(windowOf(request.window))
    return typedOutcomeOf<CommandResult.ScreenshotResult>(runner.run(request.app, command)).toAnswer(::screenshotAnswer)
}

private fun numberedAnswer(
    request: ScreenshotRequest,
    runner: CommandRunner,
    marks: MarkStore,
): ToolAnswer {
    val command = Command.Screenshot(windowOf(request.window), withTree = true)
    val outcome = typedOutcomeOf<CommandResult.ScreenshotResult>(runner.run(request.app, command))
    return outcome.toAnswer { answer -> numberedScreenshotAnswer(answer, marks) }
}

private fun screenshotAnswer(answer: AppAnswer<CommandResult.ScreenshotResult>): ToolAnswer {
    val result = answer.result
    if (decodePng(result.pngBase64) == null) return failedWith(invalidImage(answer.app))
    val text = withWarnings(capturedText(result), screenCaptureNotes(result))
    return ToolAnswer.Succeeded(text, screenshotJson(result), images = listOf(result.pngBase64))
}

private fun numberedScreenshotAnswer(
    answer: AppAnswer<CommandResult.ScreenshotResult>,
    marks: MarkStore,
): ToolAnswer {
    val shot =
        when (val marked = markScreenshot(answer.app, answer.result)) {
            is MarkedShot.Failed -> return failedWith(marked.failure)
            is MarkedShot.Drawn -> marked
        }
    val saveNote = saveMarks(answer.app, shot.numbered, marks)
    val nodes = shot.numbered.choice.nodes
    val lead = "${capturedText(answer.result)} ${McpMarkText.numberedLead(nodes.size)}"
    val warnings = screenCaptureNotes(answer.result) + shot.notes + listOfNotNull(saveNote)
    val text = withWarnings((listOf(lead) + MarkListPrinter.lines(nodes)).joinToString(LINE_BREAK), warnings)
    val json = numberedScreenshotJson(answer.result, shot.numbered)
    return ToolAnswer.Succeeded(text, json, images = listOf(base64Of(shot.png)))
}

internal fun base64Of(png: ByteArray): String = Base64.getEncoder().encodeToString(png)

private fun capturedText(result: CommandResult.ScreenshotResult): String =
    ScreenshotText.captured(result.width, result.height, result.scale)
