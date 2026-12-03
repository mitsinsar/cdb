package com.mitsinsar.cdb.agent.clipboard

import java.awt.Image
import java.io.File
import java.nio.ByteBuffer
import java.nio.CharBuffer

internal const val BYTES_PER_CHAR = 2L
private const val BYTES_PER_PIXEL = 4L

internal fun heldBytesOf(data: Any): Long =
    when (data) {
        is String -> data.length * BYTES_PER_CHAR
        is ByteArray -> data.size.toLong()
        is ByteBuffer -> data.remaining().toLong()
        is CharBuffer -> data.remaining() * BYTES_PER_CHAR
        is Image -> imageBytesOf(data)
        is List<*> -> pathBytesOf(data)
        else -> 0L
    }

private fun imageBytesOf(image: Image): Long {
    val width = image.getWidth(null).coerceAtLeast(0).toLong()
    val height = image.getHeight(null).coerceAtLeast(0).toLong()
    return width * height * BYTES_PER_PIXEL
}

private fun pathBytesOf(list: List<*>): Long =
    list.filterIsInstance<File>().sumOf { file -> file.path.length.toLong() } * BYTES_PER_CHAR
