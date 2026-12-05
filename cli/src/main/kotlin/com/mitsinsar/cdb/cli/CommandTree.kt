package com.mitsinsar.cdb.cli

import com.github.ajalt.clikt.core.CliktCommand
import com.github.ajalt.clikt.core.subcommands
import com.mitsinsar.cdb.cli.accessibility.AccessibilityCommand
import com.mitsinsar.cdb.cli.attach.AttachCommand
import com.mitsinsar.cdb.cli.attach.AttachCommandSetup
import com.mitsinsar.cdb.cli.attach.systemAttachTools
import com.mitsinsar.cdb.cli.check.AssertCommand
import com.mitsinsar.cdb.cli.check.FindCommand
import com.mitsinsar.cdb.cli.clipboard.ClipboardCommand
import com.mitsinsar.cdb.cli.clipboard.ClipboardGetCommand
import com.mitsinsar.cdb.cli.clipboard.ClipboardSetCommand
import com.mitsinsar.cdb.cli.devices.DevicesCommand
import com.mitsinsar.cdb.cli.devices.probeApp
import com.mitsinsar.cdb.cli.diagnosis.systemDiagnoseNoApp
import com.mitsinsar.cdb.cli.dialog.DialogCancelCommand
import com.mitsinsar.cdb.cli.dialog.DialogChooseCommand
import com.mitsinsar.cdb.cli.dialog.DialogCommand
import com.mitsinsar.cdb.cli.dialog.DialogEnvironment
import com.mitsinsar.cdb.cli.dump.DumpCommand
import com.mitsinsar.cdb.cli.gesture.DOUBLE_TAP_KIND
import com.mitsinsar.cdb.cli.gesture.DragCommand
import com.mitsinsar.cdb.cli.gesture.HOVER_KIND
import com.mitsinsar.cdb.cli.gesture.LongPressCommand
import com.mitsinsar.cdb.cli.gesture.PointerGestureCommand
import com.mitsinsar.cdb.cli.gesture.RIGHT_CLICK_KIND
import com.mitsinsar.cdb.cli.gesture.ScrollCommand
import com.mitsinsar.cdb.cli.gesture.TAP_KIND
import com.mitsinsar.cdb.cli.info.InfoCommand
import com.mitsinsar.cdb.cli.input.KeyCommand
import com.mitsinsar.cdb.cli.input.PasteCommand
import com.mitsinsar.cdb.cli.input.TypeCommand
import com.mitsinsar.cdb.cli.inspect.InspectCommand
import com.mitsinsar.cdb.cli.kill.AppKiller
import com.mitsinsar.cdb.cli.kill.KillCommand
import com.mitsinsar.cdb.cli.launch.LaunchCommand
import com.mitsinsar.cdb.cli.logcat.LogcatCommand
import com.mitsinsar.cdb.cli.marks.systemMarkStore
import com.mitsinsar.cdb.cli.mcp.McpCommand
import com.mitsinsar.cdb.cli.menu.MenuCommand
import com.mitsinsar.cdb.cli.open.OpenCommand
import com.mitsinsar.cdb.cli.progress.WaitEnvironment
import com.mitsinsar.cdb.cli.quit.QuitCommand
import com.mitsinsar.cdb.cli.quit.awaitProcessExit
import com.mitsinsar.cdb.cli.quit.systemQuitSetup
import com.mitsinsar.cdb.cli.record.RecordCommand
import com.mitsinsar.cdb.cli.record.systemRecordSetup
import com.mitsinsar.cdb.cli.restart.RestartCommand
import com.mitsinsar.cdb.cli.screenshot.ScreenshotCommand
import com.mitsinsar.cdb.cli.script.RunCommand
import com.mitsinsar.cdb.cli.script.RunSetup
import com.mitsinsar.cdb.cli.shell.ShellCommand
import com.mitsinsar.cdb.cli.shell.ShellSetup
import com.mitsinsar.cdb.cli.shell.systemLineSource
import com.mitsinsar.cdb.cli.state.StateCommand
import com.mitsinsar.cdb.cli.wait.WaitCommand
import com.mitsinsar.cdb.cli.window.WindowCommandSetup
import com.mitsinsar.cdb.cli.window.WindowsCommand
import com.mitsinsar.cdb.cli.window.windowCommand
import com.mitsinsar.cdb.client.discovery.AppDirectory
import java.nio.file.Path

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
): List<CliktCommand> {
    val waitEnvironment = WaitEnvironment(::monotonicMillis, terminals.isStderrTerminal)
    return listOf(
        DevicesCommand(directory, ::probeApp, systemDiagnoseNoApp(directory)),
        InfoCommand(cliRunner(directory)),
        WindowsCommand(cliRunner(directory)),
        DumpCommand(cliRunner(directory)),
        PointerGestureCommand(cliRunner(directory), TAP_KIND, waitEnvironment),
        PointerGestureCommand(cliRunner(directory), DOUBLE_TAP_KIND, waitEnvironment),
        PointerGestureCommand(cliRunner(directory), RIGHT_CLICK_KIND, waitEnvironment),
        PointerGestureCommand(cliRunner(directory), HOVER_KIND, waitEnvironment),
        LongPressCommand(cliRunner(directory), waitEnvironment),
        ScrollCommand(cliRunner(directory), waitEnvironment),
        DragCommand(cliRunner(directory), waitEnvironment),
        FindCommand(cliRunner(directory)),
        AccessibilityCommand(cliRunner(directory)),
        StateCommand(cliRunner(directory)),
        OpenCommand(cliRunner(directory)),
        AssertCommand(cliRunner(directory)),
        TypeCommand(cliRunner(directory), waitEnvironment),
        KeyCommand(cliRunner(directory), waitEnvironment),
        PasteCommand(cliRunner(directory), waitEnvironment),
        clipboardCommand(directory, terminals.isStdoutTerminal),
        dialogCommand(directory),
        MenuCommand(cliRunner(directory)),
        windowCommand(directory, windowSetup(directory, terminals.isStderrTerminal)),
        ScreenshotCommand(cliRunner(directory), systemMarkStore(directory.home)),
        RecordCommand(systemRecordSetup(cliRunner(directory), terminals.isStderrTerminal)),
        InspectCommand(inspectSetup(directory)),
        WaitCommand(cliRunner(directory), waitEnvironment),
    )
}

private fun lifecycleCommands(
    directory: AppDirectory,
    terminals: OutputTerminals,
): List<CliktCommand> =
    listOf(
        LogcatCommand(directory, logcatSetup(directory)),
        LaunchCommand(directory, launchCommandSetup(directory, terminals.isStderrTerminal)),
        attachCommand(directory, terminals.isStderrTerminal),
        KillCommand(directory, killTools(directory)),
        QuitCommand(
            directory,
            systemQuitSetup(
                cliRunner(directory),
                AppKiller(directory, killTools(directory)),
                terminals.isStderrTerminal,
            ),
        ),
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
            ShellSetup(
                { stepCommand(directory) },
                systemLineSource(),
                terminals.isStderrTerminal,
                ::monotonicMillis,
                systemDiagnoseNoApp(directory),
            ),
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

private fun dialogCommand(directory: AppDirectory): CliktCommand {
    val environment = DialogEnvironment(Path.of("").toAbsolutePath(), System.getProperty("os.name"))
    return DialogCommand().subcommands(
        DialogChooseCommand(cliRunner(directory), environment),
        DialogCancelCommand(cliRunner(directory), environment.osName),
    )
}

private fun windowSetup(
    directory: AppDirectory,
    isStderrTerminal: Boolean,
): WindowCommandSetup = WindowCommandSetup(cliRunner(directory), ::awaitProcessExit, isStderrTerminal)
