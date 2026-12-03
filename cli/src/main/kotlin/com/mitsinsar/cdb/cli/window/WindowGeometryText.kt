package com.mitsinsar.cdb.cli.window

import com.mitsinsar.cdb.cli.text.quoted
import com.mitsinsar.cdb.protocol.request.WINDOW_MAX_COORDINATE
import com.mitsinsar.cdb.protocol.request.WINDOW_MAX_SIZE

internal object WindowGeometryText {
    const val POSITION_HELP =
        "Where to put the window's top-left corner, as x,y in screen points. Put -- before a negative position."
    const val SIZE_HELP = "The window's new size, as widthxheight in screen points."

    fun notAPosition(text: String): String =
        "Give the position as x,y in screen points, such as 100,80, not ${quoted(text)}."

    fun notASize(text: String): String =
        "Give the size as widthxheight in screen points, such as 1280x800, not ${quoted(text)}."

    fun positionOutOfRange(
        x: Long,
        y: Long,
    ): String = "The position must be within $WINDOW_MAX_COORDINATE points of 0,0, not $x,$y."

    fun sizeOutOfRange(
        width: Long,
        height: Long,
    ): String = "The size must be from 1x1 to ${WINDOW_MAX_SIZE}x$WINDOW_MAX_SIZE, not ${width}x$height."
}
