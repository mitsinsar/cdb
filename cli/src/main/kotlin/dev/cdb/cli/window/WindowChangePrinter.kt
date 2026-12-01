package dev.cdb.cli.window

import dev.cdb.cli.output.jsonNumber
import dev.cdb.cli.output.jsonObjectOf
import dev.cdb.protocol.discovery.PortFile
import dev.cdb.protocol.json.JsonObject
import dev.cdb.protocol.json.JsonString
import dev.cdb.protocol.window.WindowInfo

internal object WindowChangePrinter {
    fun json(
        app: PortFile,
        window: WindowInfo,
    ): JsonObject =
        jsonObjectOf(
            "name" to JsonString(app.name),
            "pid" to jsonNumber(app.pid),
            "window" to windowJson(window),
        )
}
