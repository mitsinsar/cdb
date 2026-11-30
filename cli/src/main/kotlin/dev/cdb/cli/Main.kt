package dev.cdb.cli

import com.github.ajalt.clikt.core.CliktCommand
import com.github.ajalt.clikt.core.subcommands
import com.github.ajalt.clikt.parsers.CommandLineParser
import dev.cdb.cli.client.ClientResult
import dev.cdb.cli.client.sendOnce
import dev.cdb.cli.devices.DevicesCommand
import dev.cdb.cli.devices.probeApp
import dev.cdb.cli.discovery.AppDirectory
import dev.cdb.cli.discovery.CdbHome
import dev.cdb.cli.discovery.isProcessAlive
import dev.cdb.cli.dump.DumpCommand
import dev.cdb.cli.gesture.DOUBLE_TAP_KIND
import dev.cdb.cli.gesture.DragCommand
import dev.cdb.cli.gesture.HOVER_KIND
import dev.cdb.cli.gesture.LongPressCommand
import dev.cdb.cli.gesture.PointerGestureCommand
import dev.cdb.cli.gesture.RIGHT_CLICK_KIND
import dev.cdb.cli.gesture.ScrollCommand
import dev.cdb.cli.gesture.TAP_KIND
import dev.cdb.cli.input.KeyCommand
import dev.cdb.cli.input.TypeCommand
import dev.cdb.cli.kill.KillCommand
import dev.cdb.cli.kill.KillTools
import dev.cdb.cli.launch.LaunchCommand
import dev.cdb.cli.launch.LaunchEnvironment
import dev.cdb.cli.launch.LauncherSetup
import dev.cdb.cli.launch.locateBundledAgent
import dev.cdb.cli.launch.ownCliJar
import dev.cdb.cli.mcp.CliCdbTools
import dev.cdb.cli.mcp.CliToolsSetup
import dev.cdb.cli.mcp.McpCommand
import dev.cdb.cli.screenshot.ScreenshotCommand
import dev.cdb.cli.stop.AppStopper
import dev.cdb.cli.wait.WaitCommand
import dev.cdb.cli.wait.WaitEnvironment
import dev.cdb.protocol.discovery.PortFile
import dev.cdb.protocol.request.Command
import java.util.UUID
import java.util.concurrent.TimeUnit

fun main(arguments: Array<String>) {
    val command = cdbCommand(AppDirectory(CdbHome.resolve(), ::isProcessAlive, System.err::println))
    CommandLineParser.main(command) { command.parseWithExitCodes(arguments.asList()) }
}

fun cdbCommand(directory: AppDirectory): CliktCommand =
    CdbCommand().subcommands(
        DevicesCommand(directory, ::probeApp),
        DumpCommand(CommandRunner(directory, ::sendOnce)),
        PointerGestureCommand(CommandRunner(directory, ::sendOnce), TAP_KIND),
        PointerGestureCommand(CommandRunner(directory, ::sendOnce), DOUBLE_TAP_KIND),
        PointerGestureCommand(CommandRunner(directory, ::sendOnce), RIGHT_CLICK_KIND),
        PointerGestureCommand(CommandRunner(directory, ::sendOnce), HOVER_KIND),
        LongPressCommand(CommandRunner(directory, ::sendOnce)),
        ScrollCommand(CommandRunner(directory, ::sendOnce)),
        DragCommand(CommandRunner(directory, ::sendOnce)),
        TypeCommand(CommandRunner(directory, ::sendOnce)),
        KeyCommand(CommandRunner(directory, ::sendOnce)),
        ScreenshotCommand(CommandRunner(directory, ::sendOnce)),
        WaitCommand(CommandRunner(directory, ::sendOnce), WaitEnvironment(::monotonicMillis, isStderrTerminal())),
        LaunchCommand(directory, ::askLaunchedInfo, launchEnvironment()),
        KillCommand(directory, killTools(directory)),
        McpCommand { CliCdbTools(cliToolsSetup(directory)) },
    )

private fun cliToolsSetup(directory: AppDirectory): CliToolsSetup =
    CliToolsSetup(
        directory = directory,
        runner = CommandRunner(directory, ::sendOnce),
        probe = ::probeApp,
        killTools = killTools(directory),
        launcher = LauncherSetup(directory, ::askLaunchedInfo, launchEnvironment(), System.err::println),
        clock = ::monotonicMillis,
    )

private fun askLaunchedInfo(
    app: PortFile,
    readTimeoutMs: Long,
): ClientResult = sendOnce(app, Command.Info, readTimeoutMs)

private fun killTools(directory: AppDirectory): KillTools =
    KillTools(
        stopper = AppStopper(::monotonicMillis, directory::removeStale),
        findProcess = { pid -> ProcessHandle.of(pid).orElse(null) },
        askInfo = { app -> sendOnce(app, Command.Info) },
    )

private fun launchEnvironment(): LaunchEnvironment =
    LaunchEnvironment(
        variables = System.getenv(),
        bundledAgent = ownCliJar()?.let(::locateBundledAgent),
        clock = ::monotonicMillis,
        pause = Thread::sleep,
        newLaunchId = { UUID.randomUUID().toString() },
        isStderrTerminal = isStderrTerminal(),
    )

private fun isStderrTerminal(): Boolean = isTerminal(currentConsoleKind())

private fun monotonicMillis(): Long = TimeUnit.NANOSECONDS.toMillis(System.nanoTime())
