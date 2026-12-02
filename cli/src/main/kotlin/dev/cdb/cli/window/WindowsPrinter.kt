package dev.cdb.cli.window

import dev.cdb.protocol.discovery.PortFile
import dev.cdb.protocol.json.JsonArray
import dev.cdb.protocol.json.JsonObject
import dev.cdb.protocol.window.WindowInfo

private const val WINDOWS_FIELD = "windows"

internal object WindowsPrinter {
    fun text(windows: List<WindowInfo>): String = windowLines(windows).joinToString("\n")

    fun json(
        app: PortFile,
        windows: List<WindowInfo>,
    ): JsonObject = appJsonOf(app, WINDOWS_FIELD to JsonArray(windows.map(::windowJson)))
}
