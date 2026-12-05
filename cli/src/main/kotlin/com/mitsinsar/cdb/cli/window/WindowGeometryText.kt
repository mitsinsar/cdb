package com.mitsinsar.cdb.cli.window

import com.mitsinsar.cdb.cli.text.quoted
import com.mitsinsar.cdb.protocol.request.WINDOW_MAX_COORDINATE
import com.mitsinsar.cdb.protocol.request.WINDOW_MAX_SIZE

internal object WindowGeometryText {
    private const val MISSING_POSITION = "Give the position as x,y or x y in screen points, such as 100,80."
    private const val MISSING_SIZE = "Give the size as widthxheight or width height in screen points, such as 1280x800."
    const val POSITION_ARGUMENT_HELP =
        "An optional window (title or index), then the position as x,y or x y. " +
            "Put -- before a negative position."
    const val SIZE_ARGUMENT_HELP = "An optional window (title or index), then the size as widthxheight or width height."
    const val WINDOW_ARGUMENT_HELP =
        "The window to change, by title or by index. A number is an index. Not needed when the app shows one window."

    fun missingGeometry(shape: GeometryShape): String =
        if (shape == GeometryShape.POSITION) MISSING_POSITION else MISSING_SIZE

    fun tooManyWords(words: List<String>): String =
        "Too many arguments: ${words.joinToString(" ") { word -> quoted(word) }}."

    fun windowGivenTwice(
        argument: String,
        flag: String,
    ): String = "The window is given twice: $argument as an argument and $flag with $WINDOW_FLAG. Give it once."

    fun notAPosition(text: String): String =
        "Give the position as x,y in screen points, such as 100,80, not ${quoted(text)}."

    fun notASize(text: String): String =
        "Give the size as widthxheight in screen points, such as 1280x800, not ${quoted(text)}."

    fun notAPositionWords(text: String): String =
        "Give the position as [window] x,y or [window] x y in screen points, such as 100,80, not ${quoted(text)}."

    fun notASizeWords(text: String): String =
        "Give the size as [window] widthxheight or [window] width height in screen points, " +
            "such as 1280x800, not ${quoted(text)}."

    fun positionOutOfRange(
        x: Long,
        y: Long,
    ): String = "The position must be within $WINDOW_MAX_COORDINATE points of 0,0, not $x,$y."

    fun sizeOutOfRange(
        width: Long,
        height: Long,
    ): String = "The size must be from 1x1 to ${WINDOW_MAX_SIZE}x$WINDOW_MAX_SIZE, not ${width}x$height."
}
