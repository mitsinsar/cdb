package dev.cdb.cli.window

import dev.cdb.cli.output.jsonNumber
import dev.cdb.cli.output.jsonObjectOf
import dev.cdb.protocol.discovery.PortFile
import dev.cdb.protocol.json.JsonArray
import dev.cdb.protocol.json.JsonObject
import dev.cdb.protocol.json.JsonString
import dev.cdb.protocol.window.WindowInfo

internal object WindowsPrinter {
    fun text(windows: List<WindowInfo>): String = windowLines(windows).joinToString("\n")

    fun json(
        app: PortFile,
        windows: List<WindowInfo>,
    ): JsonObject =
        jsonObjectOf(
            "name" to JsonString(app.name),
            "pid" to jsonNumber(app.pid),
            "windows" to JsonArray(windows.map(::windowJson)),
        )
}
