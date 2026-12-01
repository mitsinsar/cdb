package dev.cdb.cli.window

import com.github.ajalt.clikt.core.Context
import dev.cdb.cli.CommandRunner
import dev.cdb.protocol.discovery.PortFile
import dev.cdb.protocol.request.WindowChange
import dev.cdb.protocol.window.WindowInfo

internal const val MINIMISE_NAME = "minimise"

internal class WindowMinimiseCommand(
    runner: CommandRunner,
) : WindowChangeCommand(MINIMISE_NAME, runner) {
    override fun help(context: Context): String = WindowChangeText.MINIMISE_HELP

    override fun helpEpilog(context: Context): String = WindowChangeText.MINIMISE_EXAMPLE

    override fun change(): WindowChange = WindowChange.Minimise

    override fun doneText(
        window: WindowInfo,
        app: PortFile,
    ): String = WindowChangeText.minimised(windowSubject(window, app))
}

internal class WindowRestoreCommand(
    runner: CommandRunner,
) : WindowChangeCommand("restore", runner) {
    override fun help(context: Context): String = WindowChangeText.RESTORE_HELP

    override fun helpEpilog(context: Context): String = WindowChangeText.RESTORE_EXAMPLE

    override fun change(): WindowChange = WindowChange.Restore

    override fun doneText(
        window: WindowInfo,
        app: PortFile,
    ): String = WindowChangeText.restored(windowSubject(window, app))
}

internal class WindowFocusCommand(
    runner: CommandRunner,
) : WindowChangeCommand("focus", runner) {
    override fun help(context: Context): String = WindowChangeText.FOCUS_HELP

    override fun helpEpilog(context: Context): String = WindowChangeText.FOCUS_EXAMPLE

    override fun change(): WindowChange = WindowChange.Focus

    override fun doneText(
        window: WindowInfo,
        app: PortFile,
    ): String = WindowChangeText.focused(windowSubject(window, app))
}
