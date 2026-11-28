package dev.cdb.cli.screenshot

import com.github.ajalt.clikt.core.Context
import com.github.ajalt.clikt.parameters.options.default
import com.github.ajalt.clikt.parameters.options.option
import com.github.ajalt.clikt.parameters.options.validate
import com.github.ajalt.clikt.parameters.types.path
import dev.cdb.cli.AppAnswer
import dev.cdb.cli.AppCommand
import dev.cdb.cli.CliText
import dev.cdb.cli.CommandFailure
import dev.cdb.cli.CommandRunner
import dev.cdb.cli.ExitCode
import dev.cdb.cli.ScreenshotText
import dev.cdb.cli.window.windowOption
import dev.cdb.protocol.discovery.PortFile
import dev.cdb.protocol.request.Command
import dev.cdb.protocol.response.CaptureMethod
import dev.cdb.protocol.response.CommandResult
import java.nio.file.Path

internal class ScreenshotCommand(
    private val runner: CommandRunner,
) : AppCommand(name = "screenshot") {
    private val output by option("-o", "--output", help = ScreenshotText.OUTPUT_OPTION_HELP)
        .path()
        .default(Path.of(ScreenshotText.DEFAULT_OUTPUT_FILE))
        .validate { path -> outputProblemOf(path)?.let { problem -> fail(problem) } }
    private val window by windowOption(ScreenshotText.WINDOW_OPTION_HELP)

    override fun help(context: Context): String = ScreenshotText.HELP

    override fun helpEpilog(context: Context): String = ScreenshotText.EXAMPLE

    override fun run() {
        val answer = answerOrExit<CommandResult.ScreenshotResult>(runner.run(options.app, Command.Screenshot(window)))
        val savedPath = savedPathOrExit(answer)
        if (answer.result.method == CaptureMethod.SCREEN_CAPTURE) echo(ScreenshotText.SCREEN_CAPTURED, err = true)
        echo(render(savedPath, answer.result))
    }

    private fun savedPathOrExit(answer: AppAnswer<CommandResult.ScreenshotResult>): Path {
        val png = decodePng(answer.result.pngBase64) ?: exitWith(invalidImage(answer.app))
        return when (val write = writePng(png, output)) {
            is PngWrite.Written -> {
                write.path
            }

            is PngWrite.Failed -> {
                exitWith(
                    CommandFailure(ExitCode.BAD_USAGE, ScreenshotText.unwritable(output, write.reason)),
                )
            }
        }
    }

    private fun render(
        savedPath: Path,
        result: CommandResult.ScreenshotResult,
    ): String {
        if (options.json) return savedScreenshotJson(savedPath, result)
        return savedPath.toString()
    }

    private fun outputProblemOf(path: Path): String? {
        if (isFolder(path)) return ScreenshotText.outputIsFolder(absolutePathOf(path))
        if (!isInExistingFolder(path)) return ScreenshotText.missingFolder(folderOf(path) ?: path)
        return null
    }

    private fun unwritable(reason: String): CommandFailure =
        CommandFailure(ExitCode.BAD_USAGE, ScreenshotText.unwritable(absolutePathOf(output), reason))

    private fun invalidImage(app: PortFile): CommandFailure =
        CommandFailure(ExitCode.AGENT_ERROR, ScreenshotText.invalidImage(CliText.appLabel(app.name, app.pid)))
}
