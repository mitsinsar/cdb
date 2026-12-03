package com.mitsinsar.cdb.cli.attach

import java.nio.ByteBuffer

internal const val CLASS_FILE_VERSION_OFFSET = 44
private const val CLASS_FILE_MAGIC = 0xCAFEBABE.toInt()
private const val CLASS_FILE_HEADER_BYTES = 8
private const val MAJOR_VERSION_OFFSET = 6

internal fun javaReleaseOfClassFile(header: ByteArray): Int? {
    if (header.size < CLASS_FILE_HEADER_BYTES) return null
    val buffer = ByteBuffer.wrap(header)
    if (buffer.getInt(0) != CLASS_FILE_MAGIC) return null
    return buffer.getShort(MAJOR_VERSION_OFFSET).toInt() - CLASS_FILE_VERSION_OFFSET
}
