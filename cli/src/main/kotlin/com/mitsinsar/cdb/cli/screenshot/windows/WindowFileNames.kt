package com.mitsinsar.cdb.cli.screenshot.windows

import java.nio.file.Path

private const val EXTENSION_DOT = '.'
private const val DEFAULT_EXTENSION = ".png"

internal fun windowFileOf(
    output: Path,
    index: Int,
): Path {
    val name = output.fileName.toString()
    val dot = name.lastIndexOf(EXTENSION_DOT)
    val stem = if (dot > 0) name.substring(0, dot) else name
    val extension = if (dot > 0) name.substring(dot) else DEFAULT_EXTENSION
    return output.resolveSibling("$stem-$index$extension")
}
