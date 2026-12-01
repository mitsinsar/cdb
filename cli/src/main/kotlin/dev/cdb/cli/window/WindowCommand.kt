package dev.cdb.cli.window

import com.github.ajalt.clikt.core.CliktCommand
import com.github.ajalt.clikt.core.Context
import dev.cdb.cli.CommandRunner

private const val MINIMISE_ALIAS = "minimize"

internal class WindowCommand : CliktCommand(name = "window") {
    override fun help(context: Context): String = WindowChangeText.WINDOW_HELP

    override fun helpEpilog(context: Context): String = WindowChangeText.WINDOW_EXAMPLE

    override fun aliases(): Map<String, List<String>> = mapOf(MINIMISE_ALIAS to listOf(MINIMISE_NAME))

    override fun run() = Unit
}

internal fun windowChangeCommands(runner: CommandRunner): List<CliktCommand> =
    listOf(
        WindowFocusCommand(runner),
        WindowMoveCommand(runner),
        WindowResizeCommand(runner),
        WindowMinimiseCommand(runner),
        WindowRestoreCommand(runner),
    )
