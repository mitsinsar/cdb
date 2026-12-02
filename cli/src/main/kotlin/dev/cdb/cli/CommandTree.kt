package dev.cdb.cli

import com.github.ajalt.clikt.core.CliktCommand
import com.github.ajalt.clikt.core.subcommands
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
import dev.cdb.cli.launch.LaunchCommand
import dev.cdb.cli.logcat.LogcatCommand
import dev.cdb.cli.marks.MemoryMarkStore
import dev.cdb.cli.marks.systemMarkStore
import dev.cdb.cli.mcp.CliCdbTools
import dev.cdb.cli.mcp.McpCommand
import dev.cdb.cli.quit.QuitCommand
import dev.cdb.cli.quit.QuitSetup
import dev.cdb.cli.quit.awaitProcessExit
import dev.cdb.cli.record.RecordCommand
import dev.cdb.cli.record.systemRecordSetup
import dev.cdb.cli.restart.RestartCommand
import dev.cdb.cli.screenshot.ScreenshotCommand
import dev.cdb.cli.script.RunCommand
import dev.cdb.cli.script.RunSetup
import dev.cdb.cli.shell.ShellCommand
import dev.cdb.cli.shell.ShellSetup
import dev.cdb.cli.shell.systemLineSource
import dev.cdb.cli.wait.WaitCommand
import dev.cdb.cli.wait.WaitEnvironment
import dev.cdb.cli.window.WindowCommandSetup
import dev.cdb.cli.window.WindowsCommand
import dev.cdb.cli.window.windowCommand
import dev.cdb.client.discovery.AppDirectory

fun cdbCommand(directory: AppDirectory): CliktCommand =
    commandTree(directory, WaitEnvironment(::monotonicMillis, isConsoleTerminal()))

// A step's stderr may be captured into run's JSON report, where wait's redrawn progress line would be noise.
internal fun stepWaitEnvironment(): WaitEnvironment = WaitEnvironment(::monotonicMillis, isStderrTerminal = false)

private fun stepCommand(directory: AppDirectory): CliktCommand = commandTree(directory, stepWaitEnvironment())

private fun commandTree(
    directory: AppDirectory,
    waitEnvironment: WaitEnvironment,
): CliktCommand =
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
        WaitCommand(cliRunner(directory), waitEnvironment),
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
        RunCommand(RunSetup(stepTree = { stepCommand(directory) }, clock = ::monotonicMillis)),
        ShellCommand(
            directory,
            ShellSetup({ stepCommand(directory) }, systemLineSource(), isConsoleTerminal(), ::monotonicMillis),
        ),
    )

private fun clipboardCommand(directory: AppDirectory): CliktCommand =
    ClipboardCommand().subcommands(
        ClipboardGetCommand(cliRunner(directory), isConsoleTerminal()),
        ClipboardSetCommand(cliRunner(directory)),
    )
