package com.mitsinsar.cdb.cli.devices

import com.mitsinsar.cdb.cli.discovery.AppInfo
import com.mitsinsar.cdb.cli.discovery.LiveApp
import com.mitsinsar.cdb.cli.output.jsonNumber
import com.mitsinsar.cdb.cli.output.jsonObjectOf
import com.mitsinsar.cdb.cli.text.alignedLines
import com.mitsinsar.cdb.cli.text.countText
import com.mitsinsar.cdb.protocol.json.JsonArray
import com.mitsinsar.cdb.protocol.json.JsonNull
import com.mitsinsar.cdb.protocol.json.JsonString
import com.mitsinsar.cdb.protocol.json.JsonValue

private const val UNKNOWN_WINDOW_COUNT = "?"

internal object DevicesPrinter {
    fun text(apps: List<LiveApp>): String = alignedLines(apps.map(::rowOf)).joinToString("\n")

    fun json(apps: List<LiveApp>): JsonArray = JsonArray(apps.map(::jsonOf))

    private fun rowOf(app: LiveApp): List<String> =
        listOf(app.portFile.name, "pid ${app.portFile.pid}", windowsLabel(app), "v${versionOf(app)}")

    private fun windowsLabel(app: LiveApp): String =
        when (val info = app.info) {
            is AppInfo.Known -> windowsLabelFor(info.windowCount)
            AppInfo.Unknown -> "$UNKNOWN_WINDOW_COUNT windows"
        }

    private fun windowsLabelFor(count: Int): String = countText(count, "window", "windows")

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
