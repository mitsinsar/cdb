package com.mitsinsar.cdb.cli.screenshot

import com.github.ajalt.clikt.core.Context
import com.github.ajalt.clikt.core.ProgramResult
import com.github.ajalt.clikt.core.UsageError
import com.github.ajalt.clikt.parameters.arguments.argument
import com.github.ajalt.clikt.parameters.arguments.optional
import com.github.ajalt.clikt.parameters.groups.provideDelegate
import com.github.ajalt.clikt.parameters.options.convert
import com.github.ajalt.clikt.parameters.options.default
import com.github.ajalt.clikt.parameters.options.flag
import com.github.ajalt.clikt.parameters.options.multiple
import com.github.ajalt.clikt.parameters.options.option
import com.github.ajalt.clikt.parameters.options.validate
import com.github.ajalt.clikt.parameters.types.int
import com.github.ajalt.clikt.parameters.types.path
import com.github.ajalt.clikt.parameters.types.restrictTo
import com.mitsinsar.cdb.cli.AppCommand
import com.mitsinsar.cdb.cli.CLI_FLAG_NAMES
import com.mitsinsar.cdb.cli.CommandRunner
import com.mitsinsar.cdb.cli.ExitCode
import com.mitsinsar.cdb.cli.GestureText
import com.mitsinsar.cdb.cli.ScreenshotText
import com.mitsinsar.cdb.cli.check.ElementTargetOptions
import com.mitsinsar.cdb.cli.gesture.TAP_FLAGS
import com.mitsinsar.cdb.cli.marks.MarkStore
import com.mitsinsar.cdb.cli.screenshot.compare.CHANNEL_MAX
import com.mitsinsar.cdb.cli.screenshot.compare.CompareFlagValues
import com.mitsinsar.cdb.cli.screenshot.compare.CompareRefusalText
import com.mitsinsar.cdb.cli.screenshot.compare.CompareText
import com.mitsinsar.cdb.cli.screenshot.compare.DEFAULT_COMPARE_THRESHOLD
import com.mitsinsar.cdb.cli.screenshot.compare.DEFAULT_COMPARE_TOLERANCE
import com.mitsinsar.cdb.cli.screenshot.compare.comparedReport
import com.mitsinsar.cdb.cli.screenshot.compare.parseMask
import com.mitsinsar.cdb.cli.screenshot.compare.parseTolerance
import com.mitsinsar.cdb.cli.screenshot.compare.takeComparedShot
import com.mitsinsar.cdb.cli.screenshot.element.ElementShotOutcome
import com.mitsinsar.cdb.cli.screenshot.element.ElementShotRequest
import com.mitsinsar.cdb.cli.screenshot.element.elementReport
import com.mitsinsar.cdb.cli.screenshot.element.saveElementShot
import com.mitsinsar.cdb.cli.screenshot.element.takeElementShot
import com.mitsinsar.cdb.cli.screenshot.windows.AllWindowsText
import com.mitsinsar.cdb.cli.screenshot.windows.allWindowsReport
import com.mitsinsar.cdb.cli.screenshot.windows.takeAllWindowShots
import com.mitsinsar.cdb.cli.window.windowOption
import com.mitsinsar.cdb.protocol.json.toJsonText
import java.nio.file.Path

internal class ScreenshotCommand(
    private val runner: CommandRunner,
    private val marks: MarkStore,
) : AppCommand(name = "screenshot") {
    private val text by argument(help = ScreenshotText.textHelp(TAP_FLAGS.selector.contains)).optional()
    private val targetOptions by ElementTargetOptions(
        ScreenshotText.TAG_HELP,
        ScreenshotText.INDEX_HELP,
        GestureText.markHelp(ScreenshotText.ELEMENT_VERB),
    )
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
        .convert { text -> parseMask(text) ?: fail(CompareRefusalText.badMask(ScreenshotFlagNames.MASK, text)) }
        .multiple()
    private val isAllWindows by option(ScreenshotFlagNames.ALL_WINDOWS, help = AllWindowsText.OPTION_HELP).flag()
    private val maskTags by option(ScreenshotFlagNames.MASK_TAG, help = ScreenshotText.MASK_TAG_OPTION_HELP).multiple()

    override fun help(context: Context): String = ScreenshotText.HELP

    override fun helpEpilog(context: Context): String = ScreenshotText.EXAMPLE

    override fun run() {
        val request = ShotRequest(options.app, window, output)
        val report =
            when (val mode = chooseScreenshotMode(modeFlags(), CLI_SCREENSHOT_NAMES)) {
                is ScreenshotMode.Invalid -> throw UsageError(mode.problem).apply { context = currentContext }
                ScreenshotMode.Plain -> plainReport(takePlainShot(request, runner))
                ScreenshotMode.Marked -> markedReport(takeMarkedShot(request, runner, marks))
                is ScreenshotMode.Compared -> comparedReport(takeComparedShot(request, mode.settings, runner))
                is ScreenshotMode.OneElement -> elementReport(saveElementShot(elementShot(request, mode), output))
                ScreenshotMode.AllWindows -> allWindowsReport(takeAllWindowShots(options.app, output, runner))
            }
        print(report)
    }

    private fun modeFlags(): ScreenshotModeFlags {
        val compare = CompareFlagValues(baseline, diff, threshold, tolerance, masks, maskTags)
        val element = targetOptions.draftChoice(text).takeIf { targetOptions.isGiven(text) }
        return ScreenshotModeFlags(isMarked, compare, element, AllWindowsFlags(isAllWindows, window != null))
    }

    private fun elementShot(
        request: ShotRequest,
        mode: ScreenshotMode.OneElement,
    ): ElementShotOutcome {
        val where = ShotWindow(request.app, request.window)
        return takeElementShot(ElementShotRequest(where, mode.target, CLI_FLAG_NAMES), runner, marks)
    }

    private fun print(report: ShotReport) {
        when (report) {
            is ShotReport.Failed -> {
                report.notes.forEach { note -> echo(note, err = true) }
                exitWith(report.failure)
            }

            is ShotReport.Printed -> {
                printPrinted(report)
            }
        }
    }

    private fun printPrinted(report: ShotReport.Printed) {
        report.notes.forEach { note -> echo(note, err = true) }
        val isDone = report.exitCode == ExitCode.DONE
        when {
            options.json -> echo(report.json.toJsonText())
            isDone -> echo(report.text)
            else -> echo(report.text, err = true)
        }
        if (!isDone) throw ProgramResult(report.exitCode.value)
    }
}

private fun outputProblemOf(path: Path): String? {
    if (isFolder(path)) return ScreenshotText.outputIsFolder(absolutePathOf(path))
    if (!isInExistingFolder(path)) return ScreenshotText.missingFolder(folderOf(path) ?: path)
    return null
}
