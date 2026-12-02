package dev.cdb.inspector

import dev.cdb.inspector.view.CapturedWindow
import dev.cdb.protocol.response.CaptureMethod
import dev.cdb.protocol.response.CommandResult
import dev.cdb.protocol.tree.WindowTree

const val SAMPLE_PNG_BASE64 = "iVBORw0KGgo="

fun sampleScreenshot(tree: WindowTree?): CommandResult.ScreenshotResult =
    CommandResult.ScreenshotResult(
        pngBase64 = SAMPLE_PNG_BASE64,
        width = 1800,
        height = 800,
        scale = 2.0,
        method = CaptureMethod.SKIKO_SNAPSHOT,
        tree = tree,
    )

internal fun sampleCaptured(tree: WindowTree): CapturedWindow =
    CapturedWindow(
        appLabel = "Sample (pid 4812)",
        screenshot = sampleScreenshot(tree),
        tree = tree,
        notes = emptyList(),
        durationMs = 118,
    )
