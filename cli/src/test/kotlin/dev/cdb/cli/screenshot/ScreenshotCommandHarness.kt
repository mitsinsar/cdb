package dev.cdb.cli.screenshot

import com.github.ajalt.clikt.core.subcommands
import com.github.ajalt.clikt.testing.CliktCommandTestResult
import com.github.ajalt.clikt.testing.test
import dev.cdb.cli.CLI_FLAG_NAMES
import dev.cdb.cli.CdbCommand
import dev.cdb.cli.CommandRunner
import dev.cdb.cli.RunnerSetup
import dev.cdb.cli.marks.MemoryMarkStore
import dev.cdb.cli.parseWithExitCodes
import dev.cdb.client.allAliveAppDirectory
import dev.cdb.client.connection.ClientResult
import dev.cdb.client.samplePortFile
import dev.cdb.protocol.request.Command
import dev.cdb.protocol.request.FEATURE_SCREENSHOT_TREE
import dev.cdb.protocol.response.CaptureMethod
import dev.cdb.protocol.response.CommandResult
import dev.cdb.protocol.response.Response
import java.nio.file.Path
import java.util.Base64

internal val NOTES = samplePortFile(pid = 101, name = "Notes")

internal data class ScreenshotRun(
    val result: CliktCommandTestResult,
    val sent: List<Command>,
)

internal class ScreenshotCommandHarness(
    private val home: Path,
) {
    val marks = MemoryMarkStore()

    fun runWithTree(
        arguments: List<String>,
        features: List<String> = listOf(FEATURE_SCREENSHOT_TREE),
        screenshot: CommandResult.ScreenshotResult = markedScreenshotOf(sampleWindow(listOf(sampleElement("Save")))),
    ): ScreenshotRun {
        val sent = mutableListOf<Command>()
        val info = CommandResult.InfoResult("0.7.0", windowCount = 1, features = features)
        val result =
            run(arguments) { command ->
                if (command == Command.Info) return@run answered(info)
                answered(screenshot).also { sent.add(command) }
            }
        return ScreenshotRun(result, sent)
    }

    fun run(
        arguments: List<String>,
        send: (Command) -> ClientResult,
    ): CliktCommandTestResult {
        val runner =
            CommandRunner(
                RunnerSetup(allAliveAppDirectory(home), CLI_FLAG_NAMES, MemoryMarkStore()),
            ) { _, command, _ -> send(command) }
        val command = CdbCommand().subcommands(ScreenshotCommand(runner, marks))
        return command.test(arguments) { argv -> command.parseWithExitCodes(argv) }
    }

    fun screenshotOf(
        png: ByteArray,
        method: CaptureMethod = CaptureMethod.SKIKO_SNAPSHOT,
    ) = CommandResult.ScreenshotResult(Base64.getEncoder().encodeToString(png), 800, 600, 2.0, method)

    fun answered(result: CommandResult) = ClientResult.Answered(Response.Outcome.Success(result))
}
