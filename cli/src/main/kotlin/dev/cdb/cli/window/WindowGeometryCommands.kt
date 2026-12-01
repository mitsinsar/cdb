package dev.cdb.cli.window

import com.github.ajalt.clikt.core.Context
import com.github.ajalt.clikt.parameters.arguments.ProcessedArgument
import com.github.ajalt.clikt.parameters.arguments.RawArgument
import com.github.ajalt.clikt.parameters.arguments.argument
import com.github.ajalt.clikt.parameters.arguments.convert
import dev.cdb.cli.CommandRunner
import dev.cdb.cli.text.positionText
import dev.cdb.cli.text.sizeText
import dev.cdb.protocol.discovery.PortFile
import dev.cdb.protocol.request.WindowChange
import dev.cdb.protocol.window.WindowInfo

internal class WindowMoveCommand(
    runner: CommandRunner,
) : WindowChangeCommand("move", runner) {
    private val position by argument("x,y", help = WindowGeometryText.POSITION_HELP).geometry(::parseWindowPosition)

    override fun help(context: Context): String = WindowChangeText.MOVE_HELP

    override fun helpEpilog(context: Context): String = WindowChangeText.MOVE_EXAMPLE

    override fun change(): WindowChange = position

    override fun doneText(
        window: WindowInfo,
        app: PortFile,
    ): String = WindowChangeText.moved(windowSubject(window, app), positionText(window.bounds))
}

internal class WindowResizeCommand(
    runner: CommandRunner,
) : WindowChangeCommand("resize", runner) {
    private val size by argument("widthxheight", help = WindowGeometryText.SIZE_HELP).geometry(::parseWindowSize)

    override fun help(context: Context): String = WindowChangeText.RESIZE_HELP

    override fun helpEpilog(context: Context): String = WindowChangeText.RESIZE_EXAMPLE

    override fun change(): WindowChange = size

    override fun doneText(
        window: WindowInfo,
        app: PortFile,
    ): String = WindowChangeText.resized(windowSubject(window, app), sizeText(window.bounds))
}

private fun <T : Any> RawArgument.geometry(parse: (String) -> GeometryRead<T>): ProcessedArgument<T, T> =
    convert { text ->
        when (val read = parse(text)) {
            is GeometryRead.Read -> read.value
            is GeometryRead.Refused -> fail(read.message)
        }
    }
