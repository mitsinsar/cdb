package dev.cdb.cli

import com.github.ajalt.clikt.core.CliktCommand
import com.github.ajalt.clikt.core.subcommands
import dev.cdb.cli.accessibility.AccessibilityCommand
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
import dev.cdb.cli.info.InfoCommand
import dev.cdb.cli.input.KeyCommand
import dev.cdb.cli.input.PasteCommand
import dev.cdb.cli.input.TypeCommand
import dev.cdb.cli.inspect.InspectCommand
import dev.cdb.cli.kill.KillCommand
import dev.cdb.cli.launch.LaunchCommand
import dev.cdb.cli.logcat.LogcatCommand
import dev.cdb.cli.marks.systemMarkStore
import dev.cdb.cli.mcp.McpCommand
import dev.cdb.cli.open.OpenCommand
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
import dev.cdb.cli.state.StateCommand
import dev.cdb.cli.wait.WaitCommand
import dev.cdb.cli.wait.WaitEnvironment
import dev.cdb.cli.window.WindowCommandSetup
import dev.cdb.cli.window.WindowsCommand
import dev.cdb.cli.window.windowCommand
import dev.cdb.client.discovery.AppDirectory

fun cdbCommand(directory: AppDirectory): CliktCommand = commandTree(directory, consoleTerminals())

private fun stepCommand(directory: AppDirectory): CliktCommand = commandTree(directory, STEP_TERMINALS)

private fun commandTree(
    directory: AppDirectory,
    terminals: OutputTerminals,
): CliktCommand =
    CdbCommand().subcommands(
        appCommands(directory, terminals) +
            lifecycleCommands(directory, terminals) +
            toolCommands(directory, terminals),
    )

private fun appCommands(
    directory: AppDirectory,
    terminals: OutputTerminals,
): List<CliktCommand> =
    listOf(
        DevicesCommand(directory, ::probeApp),
        InfoCommand(cliRunner(directory)),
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
        AccessibilityCommand(cliRunner(directory)),
        StateCommand(cliRunner(directory)),
        OpenCommand(cliRunner(directory)),
        AssertCommand(cliRunner(directory)),
        TypeCommand(cliRunner(directory)),
        KeyCommand(cliRunner(directory)),
        PasteCommand(cliRunner(directory)),
        clipboardCommand(directory, terminals.isStdoutTerminal),
        windowCommand(directory, windowSetup(directory, terminals.isStderrTerminal)),
        ScreenshotCommand(cliRunner(directory), systemMarkStore(directory.home)),
        RecordCommand(systemRecordSetup(cliRunner(directory), terminals.isStderrTerminal)),
        InspectCommand(inspectSetup(directory)),
        WaitCommand(cliRunner(directory), WaitEnvironment(::monotonicMillis, terminals.isStderrTerminal)),
    )

private fun lifecycleCommands(
    directory: AppDirectory,
    terminals: OutputTerminals,
): List<CliktCommand> =
    listOf(
        LogcatCommand(directory, logcatSetup(directory)),
        LaunchCommand(directory, launchCommandSetup(directory, terminals.isStderrTerminal)),
        attachCommand(directory, terminals.isStderrTerminal),
        KillCommand(directory, killTools(directory)),
        QuitCommand(directory, QuitSetup(cliRunner(directory), ::awaitProcessExit, terminals.isStderrTerminal)),
        RestartCommand(directory, launchCommandSetup(directory, terminals.isStderrTerminal), killTools(directory)),
    )

private fun toolCommands(
    directory: AppDirectory,
    terminals: OutputTerminals,
): List<CliktCommand> =
    listOf(
        McpCommand { mcpToolsSession(directory) },
        RunCommand(
            RunSetup(stepTree = { stepCommand(directory) }, clock = ::monotonicMillis, environment = System::getenv),
        ),
        ShellCommand(
            directory,
            ShellSetup({ stepCommand(directory) }, systemLineSource(), terminals.isStderrTerminal, ::monotonicMillis),
        ),
    )

private fun attachCommand(
    directory: AppDirectory,
    isStderrTerminal: Boolean,
): CliktCommand =
    AttachCommand(
        directory,
        systemAttachTools(::askLaunchedInfo, ::monotonicMillis),
        AttachCommandSetup(launchEnvironment(isStderrTerminal).bundledAgent, isStderrTerminal),
    )

private fun clipboardCommand(
    directory: AppDirectory,
    isStdoutTerminal: Boolean,
): CliktCommand =
    ClipboardCommand().subcommands(
        ClipboardGetCommand(cliRunner(directory), isStdoutTerminal),
        ClipboardSetCommand(cliRunner(directory)),
    )

private fun windowSetup(
    directory: AppDirectory,
    isStderrTerminal: Boolean,
): WindowCommandSetup = WindowCommandSetup(cliRunner(directory), ::awaitProcessExit, isStderrTerminal)
