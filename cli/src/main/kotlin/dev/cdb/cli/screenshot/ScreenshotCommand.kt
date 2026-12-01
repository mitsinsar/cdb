package dev.cdb.cli.screenshot

import com.github.ajalt.clikt.core.Context
import com.github.ajalt.clikt.core.ProgramResult
import com.github.ajalt.clikt.core.UsageError
import com.github.ajalt.clikt.parameters.options.convert
import com.github.ajalt.clikt.parameters.options.default
import com.github.ajalt.clikt.parameters.options.flag
import com.github.ajalt.clikt.parameters.options.multiple
import com.github.ajalt.clikt.parameters.options.option
import com.github.ajalt.clikt.parameters.options.validate
import com.github.ajalt.clikt.parameters.types.int
import com.github.ajalt.clikt.parameters.types.path
import com.github.ajalt.clikt.parameters.types.restrictTo
import dev.cdb.cli.AppAnswer
import dev.cdb.cli.AppCommand
import dev.cdb.cli.CommandFailure
import dev.cdb.cli.CommandRunner
import dev.cdb.cli.ExitCode
import dev.cdb.cli.ScreenshotText
import dev.cdb.cli.marks.MarkStore
import dev.cdb.cli.screenshot.compare.BaselineCheck
import dev.cdb.cli.screenshot.compare.CHANNEL_MAX
import dev.cdb.cli.screenshot.compare.CapturedImage
import dev.cdb.cli.screenshot.compare.CompareChoice
import dev.cdb.cli.screenshot.compare.CompareFlagValues
import dev.cdb.cli.screenshot.compare.CompareOutcome
import dev.cdb.cli.screenshot.compare.CompareRefusalText
import dev.cdb.cli.screenshot.compare.CompareText
import dev.cdb.cli.screenshot.compare.ComparedScreenshot
import dev.cdb.cli.screenshot.compare.DEFAULT_COMPARE_THRESHOLD
import dev.cdb.cli.screenshot.compare.DEFAULT_COMPARE_TOLERANCE
import dev.cdb.cli.screenshot.compare.PreparedCompare
import dev.cdb.cli.screenshot.compare.checkedBaseline
import dev.cdb.cli.screenshot.compare.chooseCompare
import dev.cdb.cli.screenshot.compare.compareScreenshot
import dev.cdb.cli.screenshot.compare.comparedScreenshotJson
import dev.cdb.cli.screenshot.compare.comparedText
import dev.cdb.cli.screenshot.compare.parseMask
import dev.cdb.cli.screenshot.compare.parseTolerance
import dev.cdb.cli.window.windowOption
import dev.cdb.protocol.json.toJsonText
import dev.cdb.protocol.request.Command
import dev.cdb.protocol.response.CaptureMethod
import dev.cdb.protocol.response.CommandResult
import java.nio.file.Path

internal class ScreenshotCommand(
    private val runner: CommandRunner,
    private val marks: MarkStore,
) : AppCommand(name = "screenshot") {
    private val output by option(ScreenshotFlagNames.OUTPUT, "--output", help = ScreenshotText.OUTPUT_OPTION_HELP)
        .path()
        .default(Path.of(ScreenshotText.DEFAULT_OUTPUT_FILE))
        .validate { path -> outputProblemOf(path)?.let { problem -> fail(problem) } }
    private val window by windowOption(ScreenshotText.WINDOW_OPTION_HELP)
    private val isMarked by option(ScreenshotFlagNames.MARKS, help = ScreenshotText.MARKS_OPTION_HELP).flag()
    private val baseline by option(ScreenshotFlagNames.COMPARE, help = ScreenshotText.COMPARE_OPTION_HELP).path()
    private val diff by option(ScreenshotFlagNames.DIFF, help = ScreenshotText.DIFF_OPTION_HELP).path()
    private val threshold by option(
        ScreenshotFlagNames.THRESHOLD,
        help = ScreenshotText.thresholdHelp(DEFAULT_COMPARE_THRESHOLD),
    ).int().restrictTo(0, CHANNEL_MAX)
    private val tolerance by option(
        ScreenshotFlagNames.TOLERANCE,
        help = ScreenshotText.toleranceHelp(CompareText.percentText(DEFAULT_COMPARE_TOLERANCE)),
    ).convert { text -> parseTolerance(text) ?: fail(CompareRefusalText.badTolerance(text)) }
    private val masks by option(ScreenshotFlagNames.MASK, help = ScreenshotText.MASK_OPTION_HELP)
        .convert { text -> parseMask(text) ?: fail(CompareRefusalText.badMask(text)) }
        .multiple()
    private val maskTags by option(ScreenshotFlagNames.MASK_TAG, help = ScreenshotText.MASK_TAG_OPTION_HELP).multiple()

    override fun help(context: Context): String = ScreenshotText.HELP

    override fun helpEpilog(context: Context): String = ScreenshotText.EXAMPLE

    override fun run() {
        val compare = requestedCompare()
        val withTree =
            isMarked ||
                compare
                    ?.settings
                    ?.maskTags
                    .orEmpty()
                    .isNotEmpty()
        val command = Command.Screenshot(window, withTree = withTree)
        val answer = answerOrExit<CommandResult.ScreenshotResult>(runner.run(options.app, command))
        when {
            isMarked -> saveMarked(answer)
            compare != null -> saveCompared(answer, compare)
            else -> savePlain(answer)
        }
    }

    private fun requestedCompare(): PreparedCompare? {
        val flags = CompareFlagValues(baseline, diff, threshold, tolerance, masks, maskTags, isMarked)
        val settings =
            when (val choice = chooseCompare(flags)) {
                is CompareChoice.Invalid -> throw UsageError(choice.problem).apply { context = currentContext }
                is CompareChoice.Chosen -> choice.settings
                CompareChoice.NotAsked -> return null
            }
        return when (val check = checkedBaseline(settings, output)) {
            is BaselineCheck.Ready -> check.prepared
            is BaselineCheck.Refused -> exitWith(check.failure)
        }
    }

    private fun savePlain(answer: AppAnswer<CommandResult.ScreenshotResult>) {
        val png = decodePng(answer.result.pngBase64) ?: exitWith(invalidImage(answer.app))
        val savedPath = savedPathOrExit(png)
        warnOfScreenCapture(answer.result)
        val json = savedScreenshotJson(savedPath, answer.result)
        echo(if (options.json) json.toJsonText() else savedPath.toString())
    }

    private fun saveMarked(answer: AppAnswer<CommandResult.ScreenshotResult>) {
        val shot =
            when (val marked = markScreenshot(answer.app, answer.result)) {
                is MarkedShot.Failed -> exitWith(marked.failure)
                is MarkedShot.Drawn -> marked
            }
        val savedPath = savedPathOrExit(shot.png)
        val saveNote = saveMarks(answer.app, shot.numbered, marks)
        warnOfScreenCapture(answer.result)
        (shot.notes + listOfNotNull(saveNote)).forEach { note -> echo(note, err = true) }
        val output = MarkedScreenshotOutput(savedPath, answer.result, shot.numbered)
        echo(if (options.json) markedScreenshotJson(output).toJsonText() else markedScreenshotText(output))
    }

    private fun saveCompared(
        answer: AppAnswer<CommandResult.ScreenshotResult>,
        prepared: PreparedCompare,
    ) {
        val png = decodePng(answer.result.pngBase64) ?: exitWith(invalidImage(answer.app))
        val image = readPng(png) ?: exitWith(notPng(answer.app))
        val savedPath = savedPathOrExit(png)
        warnOfScreenCapture(answer.result)
        when (val outcome = compareScreenshot(answer, CapturedImage(pixelImageOf(image), savedPath), prepared)) {
            is CompareOutcome.Failed -> {
                exitWith(outcome.failure)
            }

            is CompareOutcome.Finished -> {
                printCompared(
                    ComparedScreenshot(savedPath, answer.result, prepared.settings, outcome),
                )
            }
        }
    }

    private fun printCompared(compared: ComparedScreenshot) {
        val isMatched = compared.outcome is CompareOutcome.Matched
        when {
            options.json -> echo(comparedScreenshotJson(compared).toJsonText())
            isMatched -> echo(comparedText(compared))
            else -> echo(comparedText(compared), err = true)
        }
        if (!isMatched) throw ProgramResult(ExitCode.CHECK_FAILED.value)
    }

    private fun warnOfScreenCapture(result: CommandResult.ScreenshotResult) {
        if (result.method == CaptureMethod.SCREEN_CAPTURE) echo(ScreenshotText.SCREEN_CAPTURED, err = true)
    }

    private fun savedPathOrExit(png: ByteArray): Path =
        when (val write = writePng(png, output)) {
            is PngWrite.Written -> write.path
            is PngWrite.Failed -> exitWith(unwritable(output, write.reason))
        }
}

private fun outputProblemOf(path: Path): String? {
    if (isFolder(path)) return ScreenshotText.outputIsFolder(absolutePathOf(path))
    if (!isInExistingFolder(path)) return ScreenshotText.missingFolder(folderOf(path) ?: path)
    return null
}

private fun unwritable(
    output: Path,
    reason: String,
): CommandFailure = CommandFailure(ExitCode.BAD_USAGE, ScreenshotText.unwritable(absolutePathOf(output), reason))
