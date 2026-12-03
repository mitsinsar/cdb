package com.mitsinsar.cdb.agent.process

private const val ESCAPE_LENGTH = 3
private const val HEX_RADIX = 16
private val ESCAPED_BYTES = Regex("(?:%[0-9A-Fa-f]{2})+")

internal fun percentDecoded(text: String): String =
    ESCAPED_BYTES.replace(text) { escapes -> decodedBytes(escapes.value) }

private fun decodedBytes(escapes: String): String =
    escapes
        .chunked(ESCAPE_LENGTH)
        .map { escape -> escape.drop(1).toInt(HEX_RADIX).toByte() }
        .toByteArray()
        .toString(Charsets.UTF_8)
