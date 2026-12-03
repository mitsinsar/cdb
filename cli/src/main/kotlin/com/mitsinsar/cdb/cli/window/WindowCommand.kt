package com.mitsinsar.cdb.cli.window

import com.github.ajalt.clikt.core.CliktCommand
import com.github.ajalt.clikt.core.Context
import com.github.ajalt.clikt.core.subcommands
import com.mitsinsar.cdb.cli.CommandRunner
import com.mitsinsar.cdb.client.discovery.AppDirectory

private const val MINIMISE_ALIAS = "minimize"

internal class WindowCommand : CliktCommand(name = "window") {
    override fun help(context: Context): String = WindowChangeText.WINDOW_HELP

    override fun helpEpilog(context: Context): String = WindowChangeText.WINDOW_EXAMPLE

    override fun aliases(): Map<String, List<String>> = mapOf(MINIMISE_ALIAS to listOf(MINIMISE_NAME))

    override fun run() = Unit
}

internal data class WindowCommandSetup(
    val runner: CommandRunner,
    val awaitExit: (Long, Long) -> Boolean,
    val isStderrTerminal: Boolean,
)

internal fun windowCommand(
    directory: AppDirectory,
    setup: WindowCommandSetup,
): CliktCommand = WindowCommand().subcommands(windowChangeCommands(setup.runner) + WindowCloseCommand(directory, setup))

internal fun windowChangeCommands(runner: CommandRunner): List<CliktCommand> =
    listOf(
        WindowFocusCommand(runner),
        WindowMoveCommand(runner),
        WindowResizeCommand(runner),
        WindowMinimiseCommand(runner),
        WindowRestoreCommand(runner),
    )
