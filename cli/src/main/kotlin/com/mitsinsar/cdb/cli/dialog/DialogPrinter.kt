package com.mitsinsar.cdb.cli.dialog

import com.mitsinsar.cdb.cli.output.jsonTextOrNull
import com.mitsinsar.cdb.cli.window.appJsonOf
import com.mitsinsar.cdb.cli.window.windowJson
import com.mitsinsar.cdb.protocol.discovery.PortFile
import com.mitsinsar.cdb.protocol.json.JsonArray
import com.mitsinsar.cdb.protocol.json.JsonBoolean
import com.mitsinsar.cdb.protocol.json.JsonObject
import com.mitsinsar.cdb.protocol.json.JsonString
import com.mitsinsar.cdb.protocol.json.JsonValue
import com.mitsinsar.cdb.protocol.response.CommandResult
import com.mitsinsar.cdb.protocol.window.WindowInfo

private const val CHOSE_ACTION = "chose"
private const val CANCELLED_ACTION = "cancelled"

internal object DialogPrinter {
    fun choseJson(
        app: PortFile,
        chosen: CommandResult.FileDialogChosen,
    ): JsonObject =
        answerJson(
            app,
            chosen.window,
            "action" to JsonString(CHOSE_ACTION),
            "paths" to pathsJson(chosen.paths),
            "filesSet" to JsonBoolean(chosen.areFilesSet),
        )

    fun cancelledJson(
        app: PortFile,
        cancelled: CommandResult.FileDialogCancelled,
    ): JsonObject =
        answerJson(
            app,
            cancelled.window,
            "action" to JsonString(CANCELLED_ACTION),
            "paths" to pathsJson(emptyList()),
        )

    private fun answerJson(
        app: PortFile,
        window: WindowInfo,
        vararg answer: Pair<String, JsonValue>,
    ): JsonObject =
        appJsonOf(
            app,
            "window" to windowJson(window),
            "title" to JsonString(window.title),
            "mode" to jsonTextOrNull(window.fileDialog?.let { dialog -> FileDialogText.modeWord(dialog.mode) }),
            *answer,
        )

    private fun pathsJson(paths: List<String>): JsonValue = JsonArray(paths.map(::JsonString))
}
