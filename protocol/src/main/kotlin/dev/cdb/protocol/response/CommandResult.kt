package dev.cdb.protocol.response

import dev.cdb.protocol.request.SLICE_ONE_COMMANDS
import dev.cdb.protocol.tree.UiNode
import dev.cdb.protocol.tree.WindowTree

sealed interface CommandResult {
    data class InfoResult(
        val agentVersion: String,
        val windowCount: Int,
        val commands: List<String> = SLICE_ONE_COMMANDS,
        val isUiStarted: Boolean = true,
    ) : CommandResult

    data class TreeResult(
        val windows: List<WindowTree>,
        val hasTestTags: Boolean,
        val isComplete: Boolean = true,
    ) : CommandResult

    data class Tapped(
        val node: UiNode?,
    ) : CommandResult

    data class Typed(
        val node: UiNode?,
        val characterCount: Int,
    ) : CommandResult

    data class Pressed(
        val node: UiNode?,
    ) : CommandResult

    data class Waited(
        val outcome: WaitOutcome,
    ) : CommandResult

    data class ScreenshotResult(
        val pngBase64: String,
        val width: Int,
        val height: Int,
        val scale: Double,
        val method: CaptureMethod,
    ) : CommandResult
}

enum class CaptureMethod { SKIKO_SNAPSHOT, PAINT, SCREEN_CAPTURE, UNKNOWN }
