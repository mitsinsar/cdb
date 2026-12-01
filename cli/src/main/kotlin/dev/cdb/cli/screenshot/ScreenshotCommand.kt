package dev.cdb.cli.screenshot

import com.github.ajalt.clikt.core.Context
import com.github.ajalt.clikt.parameters.options.default
import com.github.ajalt.clikt.parameters.options.flag
import com.github.ajalt.clikt.parameters.options.option
import com.github.ajalt.clikt.parameters.options.validate
import com.github.ajalt.clikt.parameters.types.path
import dev.cdb.cli.AppAnswer
import dev.cdb.cli.AppCommand
import dev.cdb.cli.CommandFailure
import dev.cdb.cli.CommandRunner
import dev.cdb.cli.ExitCode
import dev.cdb.cli.ScreenshotText
import dev.cdb.cli.marks.MarkStore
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
    private val output by option("-o", "--output", help = ScreenshotText.OUTPUT_OPTION_HELP)
        .path()
        .default(Path.of(ScreenshotText.DEFAULT_OUTPUT_FILE))
        .validate { path -> outputProblemOf(path)?.let { problem -> fail(problem) } }
    private val window by windowOption(ScreenshotText.WINDOW_OPTION_HELP)
    private val isMarked by option("--marks", help = ScreenshotText.MARKS_OPTION_HELP).flag()

    override fun help(context: Context): String = ScreenshotText.HELP

    override fun helpEpilog(context: Context): String = ScreenshotText.EXAMPLE

    override fun run() {
        val command = Command.Screenshot(window, withTree = isMarked)
        val answer = answerOrExit<CommandResult.ScreenshotResult>(runner.run(options.app, command))
        if (isMarked) saveMarked(answer) else savePlain(answer)
    }

    private fun savePlain(answer: AppAnswer<CommandResult.ScreenshotResult>) {
        val png = decodePng(answer.result.pngBase64) ?: exitWith(invalidImage(answer.app))
        val savedPath = savedPathOrExit(png)
        warnOfScreenCapture(answer.result)
        echo(render(savedPath, answer.result))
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
        echo(renderMarked(MarkedScreenshotOutput(savedPath, answer.result, shot.numbered)))
    }

    private fun warnOfScreenCapture(result: CommandResult.ScreenshotResult) {
        if (result.method == CaptureMethod.SCREEN_CAPTURE) echo(ScreenshotText.SCREEN_CAPTURED, err = true)
    }

    private fun savedPathOrExit(png: ByteArray): Path =
        when (val write = writePng(png, output)) {
            is PngWrite.Written -> write.path
            is PngWrite.Failed -> exitWith(unwritable(output, write.reason))
        }

    private fun render(
        savedPath: Path,
        result: CommandResult.ScreenshotResult,
    ): String {
        if (options.json) return savedScreenshotJson(savedPath, result).toJsonText()
        return savedPath.toString()
    }

    private fun renderMarked(marked: MarkedScreenshotOutput): String {
        if (options.json) return markedScreenshotJson(marked).toJsonText()
        return markedScreenshotText(marked)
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
