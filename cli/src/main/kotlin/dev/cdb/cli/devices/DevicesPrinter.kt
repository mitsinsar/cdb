package dev.cdb.cli.devices

import dev.cdb.cli.discovery.AppInfo
import dev.cdb.cli.discovery.LiveApp
import dev.cdb.cli.output.jsonNumber
import dev.cdb.cli.output.jsonObjectOf
import dev.cdb.protocol.json.JsonArray
import dev.cdb.protocol.json.JsonNull
import dev.cdb.protocol.json.JsonString
import dev.cdb.protocol.json.JsonValue
import dev.cdb.protocol.json.toJsonText

private const val COLUMN_SEPARATOR = "  "
private const val UNKNOWN_WINDOW_COUNT = "?"

internal object DevicesPrinter {
    fun text(apps: List<LiveApp>): String {
        val rows = apps.map(::rowOf)
        val widths = columnWidths(rows)
        return rows.joinToString("\n") { row -> alignedLine(row, widths) }
    }

    fun json(apps: List<LiveApp>): String = JsonArray(apps.map(::jsonOf)).toJsonText()

    private fun rowOf(app: LiveApp): List<String> =
        listOf(app.portFile.name, "pid ${app.portFile.pid}", windowsLabel(app), "v${versionOf(app)}")

    private fun columnWidths(rows: List<List<String>>): List<Int> {
        val columnCount = rows.maxOfOrNull { row -> row.size } ?: 0
        return List(columnCount) { column -> rows.maxOf { row -> row[column].length } }
    }

    private fun alignedLine(
        row: List<String>,
        widths: List<Int>,
    ): String {
        val paddedCells = row.dropLast(1).mapIndexed { column, cell -> cell.padEnd(widths[column]) }
        return (paddedCells + row.last()).joinToString(COLUMN_SEPARATOR)
    }

    private fun windowsLabel(app: LiveApp): String =
        when (val info = app.info) {
            is AppInfo.Known -> windowsLabelFor(info.windowCount)
            AppInfo.Unknown -> "$UNKNOWN_WINDOW_COUNT windows"
        }

    private fun windowsLabelFor(count: Int): String = if (count == 1) "1 window" else "$count windows"

    private fun jsonOf(app: LiveApp): JsonValue =
        jsonObjectOf(
            "name" to JsonString(app.portFile.name),
            "pid" to jsonNumber(app.portFile.pid),
            "windowCount" to windowCountJson(app),
            "agentVersion" to JsonString(versionOf(app)),
        )

    private fun windowCountJson(app: LiveApp): JsonValue =
        when (val info = app.info) {
            is AppInfo.Known -> jsonNumber(info.windowCount.toLong())
            AppInfo.Unknown -> JsonNull
        }

    private fun versionOf(app: LiveApp): String =
        when (val info = app.info) {
            is AppInfo.Known -> info.agentVersion
            AppInfo.Unknown -> app.portFile.agentVersion
        }
}
