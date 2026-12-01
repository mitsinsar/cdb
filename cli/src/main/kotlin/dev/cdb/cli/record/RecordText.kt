package dev.cdb.cli.record

import dev.cdb.cli.DurationText
import dev.cdb.cli.MILLIS_PER_SECOND
import dev.cdb.protocol.request.WindowSelector
import java.math.BigDecimal
import java.math.RoundingMode
import java.nio.file.Path

private const val MILLIS_PER_MINUTE = 60_000L
private const val SHOWN_DECIMALS = 1

internal object RecordText {
    const val HELP = "Record a window as an animated GIF, or as PNG frames, until the timeout or Ctrl-C."
    const val EXAMPLE = "Example: cdb record -o demo.gif --timeout 20s"
    const val OUTPUT_HELP = "The GIF to write; must end in .gif. An existing file is replaced when the recording ends."
    const val FRAMES_HELP =
        "Write each frame as frame-00001.png … into this folder, created if missing; it must be empty."
    const val WINDOW_HELP =
        "Window to record, by title or by index. A number is an index. The first showing window by default."
    const val FRAME_NOT_PNG = "the app sent a frame that is not a PNG image"
    const val NO_FRAMES = "no frame was recorded"

    fun fpsHelp(
        default: Int,
        max: Int,
    ): String = "Frames a second to try for, 1 to $max. Default: $default."

    fun timeoutHelp(
        defaultMs: Long,
        maxMs: Long,
    ): String =
        "Stop after this long, ${DurationText.CLI_FORMAT}, at most ${recordDurationText(maxMs)}. " +
            "Default: ${recordDurationText(defaultMs)}."

    fun started(
        settings: RecordSettings,
        appName: String,
    ): String =
        "Recording ${windowText(settings.window)} of $appName at ${settings.fps} frames a second " +
            "for ${recordDurationText(settings.timeoutMs)}. Press Ctrl-C to stop."

    fun windowClosed(
        window: WindowSelector?,
        appName: String,
        elapsedMs: Long,
    ): String =
        "${windowText(window).replaceFirstChar(Char::uppercaseChar)} of $appName closed after " +
            "${secondsText(elapsedMs)}; the recording stops there."

    fun appStopped(
        appLabel: String,
        elapsedMs: Long,
    ): String = "$appLabel stopped answering after ${secondsText(elapsedMs)}; the recording stops there."

    fun framesFailed(failures: FailedFrames): String =
        "${screenshotsText(failures.count)} failed during the recording; the frame before each one is shown longer. " +
            firstFailureText(failures)

    fun everyLaterFrameFailed(
        path: Path,
        failures: FailedFrames,
    ): String =
        "Every screenshot after the first failed (${screenshotsText(failures.count)}), " +
            "so $path holds only the first frame. ${firstFailureText(failures)}"

    fun unwritable(
        path: Path,
        reason: String,
    ): String = "Could not write the recording to $path: $reason"

    fun recorded(
        path: Path,
        summary: RecordSummary,
    ): String {
        val frames = if (summary.frames == 1) "1 frame" else "${summary.frames} frames"
        val rate = summary.frames * MILLIS_PER_SECOND.toDouble() / summary.durationMs.coerceAtLeast(1)
        return "$path: $frames over ${secondsText(summary.durationMs)} (${decimalText(rate)} a second)."
    }
}

internal fun recordDurationText(millis: Long): String {
    if (millis % MILLIS_PER_MINUTE == 0L) return "${millis / MILLIS_PER_MINUTE}m"
    return DurationText.of(millis)
}

private fun windowText(window: WindowSelector?): String =
    when (window) {
        null -> "the first showing window"
        is WindowSelector.ByIndex -> "window ${window.index}"
        is WindowSelector.ByTitle -> "window \"${window.title}\""
    }

private fun screenshotsText(count: Int): String = if (count == 1) "1 screenshot" else "$count screenshots"

private fun firstFailureText(failures: FailedFrames): String = "First failure: ${failures.first?.message.orEmpty()}"

private fun secondsText(millis: Long): String = "${decimalText(millis.toDouble() / MILLIS_PER_SECOND)}s"

private fun decimalText(value: Double): String =
    BigDecimal(value).setScale(SHOWN_DECIMALS, RoundingMode.HALF_UP).stripTrailingZeros().toPlainString()
