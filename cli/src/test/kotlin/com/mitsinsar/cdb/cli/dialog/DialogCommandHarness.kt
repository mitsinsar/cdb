package com.mitsinsar.cdb.cli.dialog

import com.github.ajalt.clikt.core.subcommands
import com.mitsinsar.cdb.cli.window.CommandTestHarness
import com.mitsinsar.cdb.protocol.request.COMMAND_DIALOG_CANCEL
import com.mitsinsar.cdb.protocol.request.COMMAND_DIALOG_CHOOSE
import com.mitsinsar.cdb.protocol.request.SLICE_ONE_COMMANDS
import com.mitsinsar.cdb.protocol.response.CommandResult
import com.mitsinsar.cdb.protocol.tree.Bounds
import com.mitsinsar.cdb.protocol.window.FileDialogInfo
import com.mitsinsar.cdb.protocol.window.FileDialogMode
import com.mitsinsar.cdb.protocol.window.WindowInfo
import com.mitsinsar.cdb.protocol.window.WindowKind
import com.mitsinsar.cdb.protocol.window.WindowState
import java.nio.file.Path

internal const val MAC_OS_NAME = "Mac OS X"
internal const val LINUX_OS_NAME = "Linux"

internal val OPEN_DIALOG =
    WindowInfo(
        index = 1,
        title = "Open",
        kind = WindowKind.DIALOG,
        bounds = Bounds(120.0, 80.0, 360.0, 160.0),
        scale = 2.0,
        states = listOf(WindowState.FOCUSED, WindowState.MODAL),
        ownerIndex = 0,
        fileDialog = FileDialogInfo(FileDialogMode.OPEN, directory = null, file = null, allowsSeveral = true),
    )

private val DIALOG_COMMANDS = SLICE_ONE_COMMANDS + listOf(COMMAND_DIALOG_CHOOSE, COMMAND_DIALOG_CANCEL)

internal val DIALOG_INFO = CommandResult.InfoResult("0.9.0", windowCount = 2, DIALOG_COMMANDS)

internal fun dialogHarness(
    home: Path,
    environment: DialogEnvironment,
): CommandTestHarness =
    CommandTestHarness(home) { runner ->
        listOf(
            DialogCommand().subcommands(
                DialogChooseCommand(runner, environment),
                DialogCancelCommand(runner, environment.osName),
            ),
        )
    }.also { harness -> harness.info = DIALOG_INFO }
