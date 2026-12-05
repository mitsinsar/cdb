package com.mitsinsar.cdb.cli.window

import com.github.ajalt.clikt.core.UsageError
import com.github.ajalt.clikt.parameters.arguments.argument
import com.github.ajalt.clikt.parameters.arguments.multiple
import com.mitsinsar.cdb.cli.AppCommand
import com.mitsinsar.cdb.protocol.request.WindowChange
import com.mitsinsar.cdb.protocol.request.WindowSelector

internal abstract class WindowTargetCommand(
    name: String,
    shape: GeometryShape,
) : AppCommand(name = name) {
    private val flagWindow by windowOption(WindowChangeText.WINDOW_OPTION_HELP)
    private val words by argument(shape.argumentName(), help = shape.argumentHelp()).multiple()
    private val read by lazy { readOrUsageError(readWindowArguments(words, shape)) }

    protected val window: WindowSelector? by lazy { windowOf(read.window) }
    protected val geometry: WindowChange? get() = read.geometry

    private fun windowOf(argumentWindow: WindowSelector?): WindowSelector? {
        val flag = flagWindow ?: return argumentWindow
        if (argumentWindow == null) return flag
        throw usageError(WindowGeometryText.windowGivenTwice(windowNameOf(argumentWindow), windowNameOf(flag)))
    }

    private fun readOrUsageError(arguments: WindowArgumentsRead): WindowArgumentsRead.Read =
        when (arguments) {
            is WindowArgumentsRead.Read -> arguments
            is WindowArgumentsRead.Refused -> throw usageError(arguments.message)
        }

    private fun usageError(message: String): UsageError = UsageError(message).apply { context = currentContext }
}

private fun GeometryShape.argumentName(): String =
    when (this) {
        GeometryShape.NONE -> "window"
        GeometryShape.POSITION -> "window x,y"
        GeometryShape.SIZE -> "window widthxheight"
    }

private fun GeometryShape.argumentHelp(): String =
    when (this) {
        GeometryShape.NONE -> WindowGeometryText.WINDOW_ARGUMENT_HELP
        GeometryShape.POSITION -> WindowGeometryText.POSITION_ARGUMENT_HELP
        GeometryShape.SIZE -> WindowGeometryText.SIZE_ARGUMENT_HELP
    }
