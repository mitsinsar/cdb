package com.mitsinsar.cdb.cli.window

import com.mitsinsar.cdb.protocol.discovery.PortFile
import com.mitsinsar.cdb.protocol.json.JsonArray
import com.mitsinsar.cdb.protocol.json.JsonObject
import com.mitsinsar.cdb.protocol.window.WindowInfo

private const val WINDOWS_FIELD = "windows"

internal object WindowsPrinter {
    fun text(windows: List<WindowInfo>): String = windowLines(windows).joinToString("\n")

    fun json(
        app: PortFile,
        windows: List<WindowInfo>,
    ): JsonObject = appJsonOf(app, WINDOWS_FIELD to JsonArray(windows.map(::windowJson)))
}
