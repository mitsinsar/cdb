package com.mitsinsar.cdb.cli.window

import com.github.ajalt.clikt.core.Context
import com.mitsinsar.cdb.cli.CommandRunner
import com.mitsinsar.cdb.protocol.request.WindowChange

internal class WindowMoveCommand(
    runner: CommandRunner,
) : WindowChangeCommand("move", GeometryShape.POSITION, runner) {
    override fun help(context: Context): String = WindowChangeText.MOVE_HELP

    override fun helpEpilog(context: Context): String = WindowChangeText.MOVE_EXAMPLE

    override fun change(): WindowChange = requireNotNull(geometry)
}

internal class WindowResizeCommand(
    runner: CommandRunner,
) : WindowChangeCommand("resize", GeometryShape.SIZE, runner) {
    override fun help(context: Context): String = WindowChangeText.RESIZE_HELP

    override fun helpEpilog(context: Context): String = WindowChangeText.RESIZE_EXAMPLE

    override fun change(): WindowChange = requireNotNull(geometry)
}
