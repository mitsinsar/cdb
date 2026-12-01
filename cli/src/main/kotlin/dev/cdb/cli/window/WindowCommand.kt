package dev.cdb.cli.window

import com.github.ajalt.clikt.core.CliktCommand
import com.github.ajalt.clikt.core.Context
import dev.cdb.cli.CommandRunner

internal class WindowCommand : CliktCommand(name = "window") {
    override fun help(context: Context): String = WindowChangeText.WINDOW_HELP

    override fun helpEpilog(context: Context): String = WindowChangeText.WINDOW_EXAMPLE

    override fun run() = Unit
}

internal fun windowChangeCommands(runner: CommandRunner): List<CliktCommand> =
    listOf(WindowMoveCommand(runner), WindowResizeCommand(runner))
