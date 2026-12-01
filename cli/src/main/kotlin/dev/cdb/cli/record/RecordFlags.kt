package dev.cdb.cli.record

import dev.cdb.cli.ScreenshotText
import dev.cdb.cli.screenshot.absolutePathOf
import dev.cdb.cli.screenshot.folderOf
import dev.cdb.cli.screenshot.isFolder
import dev.cdb.cli.screenshot.isInExistingFolder
import dev.cdb.cli.screenshot.reasonOf
import dev.cdb.protocol.request.WindowSelector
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

internal object RecordFlagNames {
    const val OUTPUT = "-o"
    const val OUTPUT_LONG = "--output"
    const val FRAMES = "--frames"
    const val FPS = "--fps"
    const val TIMEOUT = "--timeout"
}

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

internal fun chooseRecord(flags: RecordFlagValues): RecordChoice {
    val problem = rateProblemOf(flags) ?: outputProblemOf(flags)
    if (problem != null) return RecordChoice.Invalid(problem)
    val output = outputOf(flags) ?: return RecordChoice.Invalid(RecordRefusalText.ONE_OUTPUT)
    return RecordChoice.Chosen(RecordSettings(output, flags.window, flags.fps, flags.timeoutMs))
}

private fun outputOf(flags: RecordFlagValues): RecordOutput? {
    val gif = flags.gif
    if (gif != null) return RecordOutput.Gif(gif)
    return flags.frames?.let(RecordOutput::Frames)
}

private fun rateProblemOf(flags: RecordFlagValues): String? {
    if (flags.fps !in fpsRange) return RecordRefusalText.fpsOutOfRange(flags.fps, fpsRange)
    if (flags.timeoutMs !in 1..RECORD_MAX_TIMEOUT_MS) return RecordRefusalText.timeoutOutOfRange(RECORD_MAX_TIMEOUT_MS)
    return null
}

private fun outputProblemOf(flags: RecordFlagValues): String? {
    val gif = flags.gif
    val frames = flags.frames
    if ((gif == null) == (frames == null)) return RecordRefusalText.ONE_OUTPUT
    if (gif != null) return gifProblemOf(gif)
    return frames?.let(::framesProblemOf)
}

private fun gifProblemOf(gif: Path): String? {
    if (isFolder(gif)) return RecordRefusalText.outputIsFolder(absolutePathOf(gif))
    if (!gif.fileName.toString().endsWith(GIF_EXTENSION, ignoreCase = true)) return RecordRefusalText.NOT_A_GIF
    if (!isInExistingFolder(gif)) return ScreenshotText.missingFolder(folderOf(gif) ?: gif)
    return null
}

private fun framesProblemOf(frames: Path): String? {
    if (!Files.exists(frames)) return null
    if (!Files.isDirectory(frames)) return RecordRefusalText.framesIsFile(frames)
    return try {
        folderContentProblemOf(frames)
    } catch (error: IOException) {
        RecordRefusalText.unreadableFrames(frames, reasonOf(error))
    }
}

private fun folderContentProblemOf(frames: Path): String? {
    val isEmpty = Files.list(frames).use { entries -> entries.findAny().isEmpty }
    if (isEmpty) return null
    return RecordRefusalText.framesNotEmpty(frames)
}
