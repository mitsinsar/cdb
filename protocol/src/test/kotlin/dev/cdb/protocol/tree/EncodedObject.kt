package dev.cdb.protocol.tree

import dev.cdb.protocol.json.JsonObject
import dev.cdb.protocol.json.JsonParseResult
import dev.cdb.protocol.json.parseJson

internal fun parseObject(text: String): JsonObject {
    val parsed = parseJson(text) as JsonParseResult.Parsed
    return parsed.value as JsonObject
}
