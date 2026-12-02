package dev.cdb.inspector.view

import dev.cdb.protocol.json.JsonObject
import dev.cdb.protocol.json.JsonString

internal fun messageJson(
    state: String,
    message: String,
): JsonObject = JsonObject(mapOf("state" to JsonString(state), "message" to JsonString(message)))
