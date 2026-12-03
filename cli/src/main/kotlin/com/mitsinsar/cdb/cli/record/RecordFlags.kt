package com.mitsinsar.cdb.cli.record

import com.mitsinsar.cdb.cli.ScreenshotText
import com.mitsinsar.cdb.cli.screenshot.absolutePathOf
import com.mitsinsar.cdb.cli.screenshot.folderOf
import com.mitsinsar.cdb.cli.screenshot.isFolder
import com.mitsinsar.cdb.cli.screenshot.isInExistingFolder
import com.mitsinsar.cdb.cli.screenshot.reasonOf
import com.mitsinsar.cdb.cli.text.FLAG_EXAMPLE
import com.mitsinsar.cdb.cli.text.ValueExample
import com.mitsinsar.cdb.protocol.request.WindowSelector
import java.io.IOException
import java.nio.file.Files
import java.nio.file.Path

internal const val RECORD_DEFAULT_FPS = 10
internal const val RECORD_MAX_FPS = 30
internal const val RECORD_DEFAULT_TIMEOUT_MS = 30_000L
internal const val RECORD_MAX_TIMEOUT_MS = 600_000L
internal const val RECORD_FINISH_WAIT_MS = 5_000L
private const val RECORD_MIN_FPS = 1
private val fpsRange = RECORD_MIN_FPS..RECORD_MAX_FPS
private const val GIF_EXTENSION = ".gif"

internal data class RecordNames(
    val output: String,
    val frames: String,
    val fps: String,
    val timeout: String,
    val example: ValueExample,
)

internal object RecordFlagNames {
    const val OUTPUT = "-o"
    const val OUTPUT_LONG = "--output"
    const val FRAMES = "--frames"
    const val FPS = "--fps"
    const val TIMEOUT = "--timeout"
}

internal val CLI_RECORD_NAMES =
    RecordNames(
        RecordFlagNames.OUTPUT,
        RecordFlagNames.FRAMES,
        RecordFlagNames.FPS,
        RecordFlagNames.TIMEOUT,
        FLAG_EXAMPLE,
    )

internal sealed interface RecordOutput {
    data class Gif(
        val path: Path,
    ) : RecordOutput

    data class Frames(
        val folder: Path,
    ) : RecordOutput
}

internal data class RecordSettings(
    val output: RecordOutput,
    val window: WindowSelector?,
    val fps: Int,
    val timeoutMs: Long,
)

internal data class RecordFlagValues(
    val gif: Path?,
    val frames: Path?,
    val window: WindowSelector?,
    val fps: Int,
    val timeoutMs: Long,
)

internal sealed interface RecordChoice {
    data class Chosen(
        val settings: RecordSettings,
    ) : RecordChoice

    data class Invalid(
        val problem: String,
    ) : RecordChoice
}

internal fun chooseRecord(
    flags: RecordFlagValues,
    names: RecordNames,
): RecordChoice {
    val refusals = RecordRefusalText(names)
    val problem = rateProblemOf(flags, refusals) ?: outputProblemOf(flags, refusals)
    if (problem != null) return RecordChoice.Invalid(problem)
    val output = outputOf(flags) ?: return RecordChoice.Invalid(refusals.oneOutput)
    return RecordChoice.Chosen(RecordSettings(output, flags.window, flags.fps, flags.timeoutMs))
}

private fun outputOf(flags: RecordFlagValues): RecordOutput? {
    val gif = flags.gif
    if (gif != null) return RecordOutput.Gif(gif)
    return flags.frames?.let(RecordOutput::Frames)
}

private fun rateProblemOf(
    flags: RecordFlagValues,
    refusals: RecordRefusalText,
): String? {
    if (flags.fps !in fpsRange) return refusals.fpsOutOfRange(flags.fps, fpsRange)
    if (flags.timeoutMs !in 1..RECORD_MAX_TIMEOUT_MS) return refusals.timeoutOutOfRange(RECORD_MAX_TIMEOUT_MS)
    return null
}

private fun outputProblemOf(
    flags: RecordFlagValues,
    refusals: RecordRefusalText,
): String? {
    val gif = flags.gif
    val frames = flags.frames
    if ((gif == null) == (frames == null)) return refusals.oneOutput
    if (gif != null) return gifProblemOf(gif, refusals)
    return frames?.let { folder -> framesProblemOf(folder, refusals) }
}

private fun gifProblemOf(
    gif: Path,
    refusals: RecordRefusalText,
): String? {
    if (isFolder(gif)) return refusals.outputIsFolder(absolutePathOf(gif))
    if (!gif.fileName.toString().endsWith(GIF_EXTENSION, ignoreCase = true)) return refusals.notAGif
    if (!isInExistingFolder(gif)) return ScreenshotText.missingFolder(folderOf(gif) ?: gif)
    return null
}

private fun framesProblemOf(
    frames: Path,
    refusals: RecordRefusalText,
): String? {
    if (!Files.exists(frames)) return null
    if (!Files.isDirectory(frames)) return refusals.framesIsFile(frames)
    return try {
        folderContentProblemOf(frames, refusals)
    } catch (error: IOException) {
        refusals.unreadableFrames(frames, reasonOf(error))
    }
}

private fun folderContentProblemOf(
    frames: Path,
    refusals: RecordRefusalText,
): String? {
    val isEmpty = Files.list(frames).use { entries -> entries.findAny().isEmpty }
    if (isEmpty) return null
    return refusals.framesNotEmpty(frames)
}
