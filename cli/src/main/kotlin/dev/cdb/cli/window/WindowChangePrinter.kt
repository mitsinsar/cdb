package dev.cdb.cli.window

import dev.cdb.cli.output.jsonNumber
import dev.cdb.cli.output.jsonObjectOf
import dev.cdb.protocol.discovery.PortFile
import dev.cdb.protocol.json.JsonBoolean
import dev.cdb.protocol.json.JsonNull
import dev.cdb.protocol.json.JsonObject
import dev.cdb.protocol.json.JsonString
import dev.cdb.protocol.window.WindowInfo

private const val NAME_FIELD = "name"
private const val PID_FIELD = "pid"
private const val WINDOW_FIELD = "window"
private const val CLOSED_FIELD = "closed"
private const val APP_EXITED_FIELD = "appExited"

internal object WindowChangePrinter {
    fun json(
        app: PortFile,
        window: WindowInfo,
    ): JsonObject =
        jsonObjectOf(
            NAME_FIELD to JsonString(app.name),
            PID_FIELD to jsonNumber(app.pid),
            WINDOW_FIELD to windowJson(window),
        )

    fun closedJson(closed: WindowCloseOutcome.Closed): JsonObject =
        jsonObjectOf(
            NAME_FIELD to JsonString(closed.app.name),
            PID_FIELD to jsonNumber(closed.app.pid),
            WINDOW_FIELD to (closed.window?.let(::windowJson) ?: JsonNull),
            CLOSED_FIELD to JsonBoolean(true),
            APP_EXITED_FIELD to JsonBoolean(closed.hasAppExited),
        )

    fun stillOpenJson(open: WindowCloseOutcome.StillOpen): JsonObject =
        jsonObjectOf(
            NAME_FIELD to JsonString(open.app.name),
            PID_FIELD to jsonNumber(open.app.pid),
            WINDOW_FIELD to windowJson(open.window),
            CLOSED_FIELD to JsonBoolean(false),
            APP_EXITED_FIELD to JsonBoolean(false),
        )
}
