package com.mitsinsar.cdb.cli.window

import com.mitsinsar.cdb.protocol.request.WINDOW_MAX_COORDINATE
import com.mitsinsar.cdb.protocol.request.WINDOW_MAX_SIZE
import com.mitsinsar.cdb.protocol.request.WindowChange

internal const val POSITION_SEPARATOR = ','
internal const val SIZE_SEPARATOR = 'x'
private const val MIN_SIZE = 1L

internal fun parseWindowPosition(text: String): GeometryRead<WindowChange.Move> {
    val (x, y) =
        numberPair(text, POSITION_SEPARATOR) ?: return GeometryRead.Refused(WindowGeometryText.notAPosition(text))
    if (!isCoordinate(x) || !isCoordinate(y)) return GeometryRead.Refused(WindowGeometryText.positionOutOfRange(x, y))
    return GeometryRead.Read(WindowChange.Move(x.toInt(), y.toInt()))
}

internal fun parseWindowSize(text: String): GeometryRead<WindowChange.Resize> {
    val (width, height) =
        numberPair(text, SIZE_SEPARATOR) ?: return GeometryRead.Refused(WindowGeometryText.notASize(text))
    if (!isSize(width) || !isSize(height)) return GeometryRead.Refused(WindowGeometryText.sizeOutOfRange(width, height))
    return GeometryRead.Read(WindowChange.Resize(width.toInt(), height.toInt()))
}

private fun numberPair(
    text: String,
    separator: Char,
): Pair<Long, Long>? {
    val parts = text.split(separator)
    if (parts.size != 2) return null
    val first = parts[0].toLongOrNull() ?: return null
    val second = parts[1].toLongOrNull() ?: return null
    return first to second
}

private fun isCoordinate(value: Long): Boolean = value in -WINDOW_MAX_COORDINATE..WINDOW_MAX_COORDINATE

private fun isSize(value: Long): Boolean = value in MIN_SIZE..WINDOW_MAX_SIZE.toLong()
