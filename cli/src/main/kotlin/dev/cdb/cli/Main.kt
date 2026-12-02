package dev.cdb.cli

import com.github.ajalt.clikt.core.CliktCommand
import com.github.ajalt.clikt.core.subcommands
import com.github.ajalt.clikt.parsers.CommandLineParser
import dev.cdb.cli.attach.AttachCommand
import dev.cdb.cli.attach.AttachCommandSetup
import dev.cdb.cli.attach.systemAttachTools
import dev.cdb.cli.check.AssertCommand
import dev.cdb.cli.check.FindCommand
import dev.cdb.cli.clipboard.ClipboardCommand
import dev.cdb.cli.clipboard.ClipboardGetCommand
import dev.cdb.cli.clipboard.ClipboardSetCommand
import dev.cdb.cli.devices.DevicesCommand
import dev.cdb.cli.devices.probeApp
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
import dev.cdb.cli.input.PasteCommand
import dev.cdb.cli.input.TypeCommand
import dev.cdb.cli.kill.KillCommand
import dev.cdb.cli.kill.KillTools
import dev.cdb.cli.launch.LaunchCommand
import dev.cdb.cli.launch.LaunchCommandSetup
import dev.cdb.cli.launch.LaunchEnvironment
import dev.cdb.cli.launch.LauncherSetup
import dev.cdb.cli.launch.locateBundledAgent
import dev.cdb.cli.launch.ownCliJar
import dev.cdb.cli.launchrecord.LaunchRecordStore
import dev.cdb.cli.logcat.LogcatCommand
import dev.cdb.cli.logcat.LogcatSetup
import dev.cdb.cli.marks.MarkStore
import dev.cdb.cli.marks.MemoryMarkStore
import dev.cdb.cli.marks.systemMarkStore
import dev.cdb.cli.mcp.CliCdbTools
import dev.cdb.cli.mcp.CliToolsSetup
import dev.cdb.cli.mcp.LifecycleSetup
import dev.cdb.cli.mcp.MCP_PARAMETER_NAMES
import dev.cdb.cli.mcp.McpCommand
import dev.cdb.cli.quit.QuitCommand
import dev.cdb.cli.quit.QuitSetup
import dev.cdb.cli.quit.awaitProcessExit
import dev.cdb.cli.record.RecordCommand
import dev.cdb.cli.record.systemRecordSetup
import dev.cdb.cli.restart.RestartCommand
import dev.cdb.cli.screenshot.ScreenshotCommand
import dev.cdb.cli.stop.AppStopper
import dev.cdb.cli.wait.WaitCommand
import dev.cdb.cli.wait.WaitEnvironment
import dev.cdb.cli.window.WindowCommandSetup
import dev.cdb.cli.window.WindowsCommand
import dev.cdb.cli.window.windowCommand
import dev.cdb.client.connection.ClientResult
import dev.cdb.client.connection.sendOnce
import dev.cdb.client.discovery.AppDirectory
import dev.cdb.client.discovery.CdbHome
import dev.cdb.client.discovery.isProcessAlive
import dev.cdb.protocol.discovery.PortFile
import dev.cdb.protocol.request.Command
import java.time.ZoneId
import java.util.UUID

private const val HEADLESS_PROPERTY = "java.awt.headless"
private const val OS_NAME_PROPERTY = "os.name"

fun main(arguments: Array<String>) {
    // Set before any AWT class loads: on macOS, AWT otherwise shows a Dock icon while the CLI draws.
    System.setProperty(HEADLESS_PROPERTY, true.toString())
    val command = cdbCommand(AppDirectory(CdbHome.resolve(), ::isProcessAlive, System.err::println))
    CommandLineParser.main(command) { command.parseWithExitCodes(arguments.asList()) }
}

fun cdbCommand(directory: AppDirectory): CliktCommand =
    CdbCommand().subcommands(
        DevicesCommand(directory, ::probeApp),
        WindowsCommand(cliRunner(directory)),
        DumpCommand(cliRunner(directory)),
        PointerGestureCommand(cliRunner(directory), TAP_KIND),
        PointerGestureCommand(cliRunner(directory), DOUBLE_TAP_KIND),
        PointerGestureCommand(cliRunner(directory), RIGHT_CLICK_KIND),
        PointerGestureCommand(cliRunner(directory), HOVER_KIND),
        LongPressCommand(cliRunner(directory)),
        ScrollCommand(cliRunner(directory)),
        DragCommand(cliRunner(directory)),
        FindCommand(cliRunner(directory)),
        AssertCommand(cliRunner(directory)),
        TypeCommand(cliRunner(directory)),
        KeyCommand(cliRunner(directory)),
        PasteCommand(cliRunner(directory)),
        clipboardCommand(directory),
        windowCommand(directory, WindowCommandSetup(cliRunner(directory), ::awaitProcessExit, isConsoleTerminal())),
        ScreenshotCommand(cliRunner(directory), systemMarkStore(directory.home)),
        RecordCommand(systemRecordSetup(cliRunner(directory))),
        WaitCommand(cliRunner(directory), WaitEnvironment(::monotonicMillis, isConsoleTerminal())),
        LogcatCommand(directory, logcatSetup(directory)),
        LaunchCommand(directory, launchCommandSetup(directory)),
        AttachCommand(
            directory,
            systemAttachTools(::askLaunchedInfo, ::monotonicMillis),
            AttachCommandSetup(launchEnvironment().bundledAgent, isConsoleTerminal()),
        ),
        KillCommand(directory, killTools(directory)),
        QuitCommand(directory, QuitSetup(cliRunner(directory), ::awaitProcessExit, isConsoleTerminal())),
        RestartCommand(directory, launchCommandSetup(directory), killTools(directory)),
        McpCommand { CliCdbTools(cliToolsSetup(directory, MemoryMarkStore())) },
    )

private fun cliRunner(directory: AppDirectory): CommandRunner =
    CommandRunner(RunnerSetup(directory, CLI_FLAG_NAMES, systemMarkStore(directory.home)), ::sendOnce)

private fun clipboardCommand(directory: AppDirectory): CliktCommand =
    ClipboardCommand().subcommands(
        ClipboardGetCommand(cliRunner(directory), isConsoleTerminal()),
        ClipboardSetCommand(cliRunner(directory)),
    )

private fun cliToolsSetup(
    directory: AppDirectory,
    marks: MarkStore,
): CliToolsSetup =
    CliToolsSetup(
        directory = directory,
        runner = CommandRunner(RunnerSetup(directory, MCP_PARAMETER_NAMES, marks), ::sendOnce),
        probe = ::probeApp,
        killTools = killTools(directory),
        launcher = LauncherSetup(directory, ::askLaunchedInfo, launchEnvironment(), System.err::println),
        attachTools = systemAttachTools(::askLaunchedInfo, ::monotonicMillis),
        bundledAgent = launchEnvironment().bundledAgent,
        clock = ::monotonicMillis,
        lifecycle = LifecycleSetup(::isProcessAlive, ::awaitProcessExit, ZoneId.systemDefault()),
        marks = marks,
    )

private fun logcatSetup(directory: AppDirectory): LogcatSetup =
    LogcatSetup(
        runner = cliRunner(directory),
        records = LaunchRecordStore(directory.home, System.err::println),
        isAlive = ::isProcessAlive,
        awaitExit = ::awaitProcessExit,
        clock = ::monotonicMillis,
        pause = Thread::sleep,
        zone = ZoneId.systemDefault(),
    )

private fun launchCommandSetup(directory: AppDirectory): LaunchCommandSetup =
    LaunchCommandSetup(::askLaunchedInfo, launchEnvironment(), LaunchRecordStore(directory.home, System.err::println))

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
        isStderrTerminal = isConsoleTerminal(),
        osName = System.getProperty(OS_NAME_PROPERTY),
    )
