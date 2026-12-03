package com.mitsinsar.cdb.agent.input

internal fun typingChunks(
    text: String,
    maxUnits: Int,
): List<String> {
    val chunks = mutableListOf<String>()
    var start = 0
    while (start < text.length) {
        val end = chunkEnd(text, start, maxUnits)
        chunks += text.substring(start, end)
        start = end
    }
    return chunks
}

private fun chunkEnd(
    text: String,
    start: Int,
    maxUnits: Int,
): Int {
    val end = minOf(start + maxUnits, text.length)
    val splitsSurrogatePair = end < text.length && end - 1 > start && text[end - 1].isHighSurrogate()
    return if (splitsSurrogatePair) end - 1 else end
}
