package com.mitsinsar.cdb.cli.window

import com.github.ajalt.clikt.core.Context
import com.mitsinsar.cdb.cli.CommandRunner
import com.mitsinsar.cdb.protocol.request.WindowChange

internal const val MINIMISE_NAME = "minimise"

internal class WindowMinimiseCommand(
    runner: CommandRunner,
) : WindowChangeCommand(MINIMISE_NAME, runner) {
    override fun help(context: Context): String = WindowChangeText.MINIMISE_HELP

    override fun helpEpilog(context: Context): String = WindowChangeText.MINIMISE_EXAMPLE

    override fun change(): WindowChange = WindowChange.Minimise
}

internal class WindowRestoreCommand(
    runner: CommandRunner,
) : WindowChangeCommand("restore", runner) {
    override fun help(context: Context): String = WindowChangeText.RESTORE_HELP

    override fun helpEpilog(context: Context): String = WindowChangeText.RESTORE_EXAMPLE

    override fun change(): WindowChange = WindowChange.Restore
}

internal class WindowFocusCommand(
    runner: CommandRunner,
) : WindowChangeCommand("focus", runner) {
    override fun help(context: Context): String = WindowChangeText.FOCUS_HELP

    override fun helpEpilog(context: Context): String = WindowChangeText.FOCUS_EXAMPLE

    override fun change(): WindowChange = WindowChange.Focus
}
