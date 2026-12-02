package dev.cdb.cli.window

import dev.cdb.cli.output.jsonNumber
import dev.cdb.cli.output.jsonObjectOf
import dev.cdb.protocol.discovery.PortFile
import dev.cdb.protocol.json.JsonObject
import dev.cdb.protocol.json.JsonString
import dev.cdb.protocol.json.JsonValue

private const val NAME_FIELD = "name"
private const val PID_FIELD = "pid"

internal fun appJsonOf(
    app: PortFile,
    vararg fields: Pair<String, JsonValue>,
): JsonObject = jsonObjectOf(NAME_FIELD to JsonString(app.name), PID_FIELD to jsonNumber(app.pid), *fields)
