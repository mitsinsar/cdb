package com.mitsinsar.cdb.inspector.view

import com.mitsinsar.cdb.protocol.json.JsonObject
import com.mitsinsar.cdb.protocol.json.JsonString

internal fun messageJson(
    state: String,
    message: String,
): JsonObject = JsonObject(mapOf("state" to JsonString(state), "message" to JsonString(message)))
