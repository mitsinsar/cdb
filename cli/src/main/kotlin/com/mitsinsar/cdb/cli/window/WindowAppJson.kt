package com.mitsinsar.cdb.cli.window

import com.mitsinsar.cdb.cli.output.jsonNumber
import com.mitsinsar.cdb.cli.output.jsonObjectOf
import com.mitsinsar.cdb.protocol.discovery.PortFile
import com.mitsinsar.cdb.protocol.json.JsonObject
import com.mitsinsar.cdb.protocol.json.JsonString
import com.mitsinsar.cdb.protocol.json.JsonValue

private const val NAME_FIELD = "name"
private const val PID_FIELD = "pid"

internal fun appJsonOf(
    app: PortFile,
    vararg fields: Pair<String, JsonValue>,
): JsonObject = jsonObjectOf(NAME_FIELD to JsonString(app.name), PID_FIELD to jsonNumber(app.pid), *fields)
