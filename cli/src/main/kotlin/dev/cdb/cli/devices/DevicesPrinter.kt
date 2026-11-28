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
        val widths = List(rows.maxOf { row -> row.size }) { column -> rows.maxOf { row -> row[column].length } }
        return rows.joinToString("\n") { row -> alignedLine(row, widths) }
    }

    fun json(apps: List<LiveApp>): String = JsonArray(apps.map(::jsonOf)).toJsonText()

    private fun rowOf(app: LiveApp): List<String> =
        listOf(app.portFile.name, "pid ${app.portFile.pid}", "${windowCountOf(app)} windows", "v${versionOf(app)}")

    private fun alignedLine(
        row: List<String>,
        widths: List<Int>,
    ): String {
        val padded =
            row.mapIndexed { column, cell ->
                if (column ==
                    row.lastIndex
                ) {
                    cell
                } else {
                    cell.padEnd(widths[column])
                }
            }
        return padded.joinToString(COLUMN_SEPARATOR)
    }

    private fun jsonOf(app: LiveApp): JsonValue =
        jsonObjectOf(
            "name" to JsonString(app.portFile.name),
            "pid" to jsonNumber(app.portFile.pid),
            "windows" to windowCountJson(app),
            "agentVersion" to JsonString(versionOf(app)),
        )

    private fun windowCountJson(app: LiveApp): JsonValue =
        when (val info = app.info) {
            is AppInfo.Known -> jsonNumber(info.windowCount.toLong())
            AppInfo.Unknown -> JsonNull
        }

    private fun windowCountOf(app: LiveApp): String =
        when (val info = app.info) {
            is AppInfo.Known -> info.windowCount.toString()
            AppInfo.Unknown -> UNKNOWN_WINDOW_COUNT
        }

    private fun versionOf(app: LiveApp): String =
        when (val info = app.info) {
            is AppInfo.Known -> info.agentVersion
            AppInfo.Unknown -> app.portFile.agentVersion
        }
}
