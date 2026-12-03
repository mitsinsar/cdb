package com.mitsinsar.cdb.cli.window

import com.mitsinsar.cdb.protocol.discovery.PortFile
import com.mitsinsar.cdb.protocol.json.JsonBoolean
import com.mitsinsar.cdb.protocol.json.JsonNull
import com.mitsinsar.cdb.protocol.json.JsonObject
import com.mitsinsar.cdb.protocol.window.WindowInfo

private const val WINDOW_FIELD = "window"
private const val CLOSED_FIELD = "closed"
private const val APP_EXITED_FIELD = "appExited"

internal object WindowChangePrinter {
    fun json(
        app: PortFile,
        window: WindowInfo,
    ): JsonObject = appJsonOf(app, WINDOW_FIELD to windowJson(window))

    fun closedJson(closed: WindowCloseOutcome.Closed): JsonObject =
        appJsonOf(
            closed.app,
            WINDOW_FIELD to (closed.window?.let(::windowJson) ?: JsonNull),
            CLOSED_FIELD to JsonBoolean(true),
            APP_EXITED_FIELD to JsonBoolean(closed.hasAppExited),
        )

    fun stillOpenJson(open: WindowCloseOutcome.StillOpen): JsonObject =
        appJsonOf(
            open.app,
            WINDOW_FIELD to windowJson(open.window),
            CLOSED_FIELD to JsonBoolean(false),
            APP_EXITED_FIELD to JsonBoolean(false),
        )
}
