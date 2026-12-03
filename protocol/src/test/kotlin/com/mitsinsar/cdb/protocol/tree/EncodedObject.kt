package com.mitsinsar.cdb.protocol.tree

import com.mitsinsar.cdb.protocol.json.JsonObject
import com.mitsinsar.cdb.protocol.json.JsonParseResult
import com.mitsinsar.cdb.protocol.json.parseJson

internal fun parseObject(text: String): JsonObject {
    val parsed = parseJson(text) as JsonParseResult.Parsed
    return parsed.value as JsonObject
}
