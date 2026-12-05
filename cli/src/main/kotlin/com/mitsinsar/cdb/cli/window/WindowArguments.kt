package com.mitsinsar.cdb.cli.window

import com.mitsinsar.cdb.protocol.request.WindowChange
import com.mitsinsar.cdb.protocol.request.WindowSelector

internal enum class GeometryShape { NONE, POSITION, SIZE }

internal sealed interface WindowArgumentsRead {
    data class Read(
        val window: WindowSelector?,
        val geometry: WindowChange?,
    ) : WindowArgumentsRead

    data class Refused(
        val message: String,
    ) : WindowArgumentsRead
}

private const val MAX_WORDS_WITH_GEOMETRY = 3

private class GeometryFormat(
    val separator: Char,
    val parse: (String) -> GeometryRead<WindowChange>,
    val notAGeometry: (String) -> String,
)

private val POSITION_FORMAT =
    GeometryFormat(POSITION_SEPARATOR, ::parseWindowPosition, WindowGeometryText::notAPositionWords)

private val SIZE_FORMAT =
    GeometryFormat(SIZE_SEPARATOR, ::parseWindowSize, WindowGeometryText::notASizeWords)

internal fun readWindowArguments(
    words: List<String>,
    shape: GeometryShape,
): WindowArgumentsRead {
    if (shape != GeometryShape.NONE && words.isEmpty()) {
        return WindowArgumentsRead.Refused(WindowGeometryText.missingGeometry(shape))
    }
    return when (shape) {
        GeometryShape.NONE -> readWindowOnly(words)
        GeometryShape.POSITION -> readWindowAndGeometry(words, POSITION_FORMAT)
        GeometryShape.SIZE -> readWindowAndGeometry(words, SIZE_FORMAT)
    }
}

private fun readWindowOnly(words: List<String>): WindowArgumentsRead {
    if (words.size > 1) return WindowArgumentsRead.Refused(WindowGeometryText.tooManyWords(words))
    return WindowArgumentsRead.Read(words.firstOrNull()?.let(::parseWindowSelector), null)
}

private fun readWindowAndGeometry(
    words: List<String>,
    format: GeometryFormat,
): WindowArgumentsRead {
    if (words.size > MAX_WORDS_WITH_GEOMETRY) return WindowArgumentsRead.Refused(WindowGeometryText.tooManyWords(words))
    return when (words.size) {
        1 -> geometryRead(null, format.parse(words[0]))
        2 -> readTwoWords(words, format)
        else -> geometryRead(words[0], readNumbers(words.drop(1), format))
    }
}

private fun readTwoWords(
    words: List<String>,
    format: GeometryFormat,
): WindowArgumentsRead {
    if (format.separator in words[1]) return geometryRead(words[0], format.parse(words[1]))
    return geometryRead(null, readNumbers(words, format))
}

private fun readNumbers(
    numbers: List<String>,
    format: GeometryFormat,
): GeometryRead<WindowChange> {
    if (numbers.any { word -> word.toLongOrNull() == null }) {
        return GeometryRead.Refused(format.notAGeometry(numbers.joinToString(" ")))
    }
    return format.parse(numbers.joinToString(format.separator.toString()))
}

private fun geometryRead(
    windowWord: String?,
    geometry: GeometryRead<WindowChange>,
): WindowArgumentsRead =
    when (geometry) {
        is GeometryRead.Read -> WindowArgumentsRead.Read(windowWord?.let(::parseWindowSelector), geometry.value)
        is GeometryRead.Refused -> WindowArgumentsRead.Refused(geometry.message)
    }
