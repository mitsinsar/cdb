package com.mitsinsar.cdb.cli.screenshot

import com.github.ajalt.clikt.core.subcommands
import com.github.ajalt.clikt.testing.CliktCommandTestResult
import com.github.ajalt.clikt.testing.test
import com.mitsinsar.cdb.cli.CLI_FLAG_NAMES
import com.mitsinsar.cdb.cli.CdbCommand
import com.mitsinsar.cdb.cli.CommandRunner
import com.mitsinsar.cdb.cli.RunnerSetup
import com.mitsinsar.cdb.cli.marks.MemoryMarkStore
import com.mitsinsar.cdb.cli.parseWithExitCodes
import com.mitsinsar.cdb.client.allAliveAppDirectory
import com.mitsinsar.cdb.client.connection.ClientResult
import com.mitsinsar.cdb.client.samplePortFile
import com.mitsinsar.cdb.protocol.request.Command
import com.mitsinsar.cdb.protocol.request.FEATURE_SCREENSHOT_TREE
import com.mitsinsar.cdb.protocol.response.CaptureMethod
import com.mitsinsar.cdb.protocol.response.CommandResult
import com.mitsinsar.cdb.protocol.response.Response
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
