package com.mitsinsar.cdb.inspector.server

import com.mitsinsar.cdb.inspector.Capture
import com.mitsinsar.cdb.inspector.InspectorSetup
import com.mitsinsar.cdb.inspector.view.CapturedWindow
import com.mitsinsar.cdb.inspector.view.capturedJson
import com.mitsinsar.cdb.inspector.view.failedJson
import com.mitsinsar.cdb.inspector.view.noWindowJson
import com.mitsinsar.cdb.inspector.view.snapshotViewOf
import com.mitsinsar.cdb.protocol.json.JsonObject
import com.mitsinsar.cdb.protocol.request.WindowSelector
import java.net.HttpURLConnection
import java.util.Base64

internal const val WINDOW_PARAMETER = "window"

internal class SnapshotRoute(
    private val setup: InspectorSetup,
) {
    fun answer(windowValue: String?): Answer {
        if (windowValue == null) return capturedAnswer(setup.session.initialWindow)
        val index =
            windowValue.toIntOrNull()?.takeIf { index -> index >= 0 }
                ?: return errorAnswer(HttpURLConnection.HTTP_BAD_REQUEST, ServerText.badWindow(windowValue))
        return capturedAnswer(WindowSelector.ByIndex(index))
    }

    private fun capturedAnswer(window: WindowSelector?): Answer {
        val startedAt = setup.clock()
        val capture = captureOrFailure(window)
        val durationMs = setup.clock() - startedAt
        return jsonAnswer(captureJson(capture, durationMs))
    }

    private fun captureOrFailure(window: WindowSelector?): Capture =
        runCatching { setup.source.capture(window) }
            .getOrElse { error -> Capture.Failed(ServerText.internalFailure(error)) }

    private fun captureJson(
        capture: Capture,
        durationMs: Long,
    ): JsonObject =
        when (capture) {
            is Capture.Taken -> takenJson(capture, durationMs)
            is Capture.NoWindow -> noWindowJson(capture.message)
            is Capture.Failed -> failedJson(capture.message)
        }

    private fun takenJson(
        taken: Capture.Taken,
        durationMs: Long,
    ): JsonObject {
        val tree = taken.screenshot.tree ?: return failedJson(ServerText.NO_TREE)
        if (!isBase64(taken.screenshot.pngBase64)) return failedJson(ServerText.NOT_A_PICTURE)
        val captured = CapturedWindow(taken.appLabel, taken.screenshot, tree, taken.notes, durationMs)
        return capturedJson(snapshotViewOf(captured, setup.wording))
    }
}

private fun isBase64(text: String): Boolean =
    text.isNotEmpty() && runCatching { Base64.getDecoder().decode(text) }.isSuccess
