package com.mitsinsar.cdb.protocol.json

sealed interface JsonParseResult {
    data class Parsed(
        val value: JsonValue,
    ) : JsonParseResult

    data class Invalid(
        val reason: String,
        val offset: Int,
    ) : JsonParseResult
}
