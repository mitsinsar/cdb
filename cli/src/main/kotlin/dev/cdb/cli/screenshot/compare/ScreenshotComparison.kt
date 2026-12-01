package dev.cdb.cli.screenshot.compare

import dev.cdb.cli.AppAnswer
import dev.cdb.cli.CommandFailure
import dev.cdb.cli.ExitCode
import dev.cdb.cli.screenshot.PixelBox
import dev.cdb.cli.screenshot.PixelImage
import dev.cdb.cli.screenshot.PngWrite
import dev.cdb.cli.screenshot.absolutePathOf
import dev.cdb.cli.screenshot.imageOf
import dev.cdb.cli.screenshot.missingTree
import dev.cdb.cli.screenshot.pngBytesOf
import dev.cdb.cli.screenshot.writePng
import dev.cdb.protocol.response.CommandResult
import java.nio.file.Path

private const val PNG_EXTENSION = ".png"
private const val EXTENSION_SEPARATOR = "."

internal data class CapturedImage(
    val image: PixelImage,
    val path: Path,
)

internal sealed interface CompareOutcome {
    sealed interface Finished : CompareOutcome

    data class Matched(
        val comparison: PixelComparison.Compared,
    ) : Finished

    data class Differed(
        val comparison: PixelComparison.Compared,
        val diffPath: Path,
    ) : Finished

    data class SizeMismatch(
        val mismatch: PixelComparison.SizeMismatch,
    ) : Finished

    data class Failed(
        val failure: CommandFailure,
    ) : CompareOutcome
}

internal fun compareWithBaseline(
    captured: CapturedImage,
    settings: CompareSettings,
    masks: List<PixelBox>,
): CompareOutcome {
    val baseline =
        when (val read = readBaseline(settings.baseline)) {
            is BaselineRead.Read -> read.image
            is BaselineRead.Refused -> return CompareOutcome.Failed(baselineFailure(settings.baseline, read))
        }
    return when (val comparison = comparePixels(ImagePair(baseline, captured.image), masks, settings.threshold)) {
        is PixelComparison.SizeMismatch -> CompareOutcome.SizeMismatch(comparison)
        is PixelComparison.Compared -> judged(captured, settings, comparison)
    }
}

internal fun baselineProblemOf(baseline: Path): CommandFailure? =
    when (val read = readBaseline(baseline)) {
        is BaselineRead.Read -> null
        is BaselineRead.Refused -> baselineFailure(baseline, read)
    }

internal fun compareScreenshot(
    answer: AppAnswer<CommandResult.ScreenshotResult>,
    captured: CapturedImage,
    settings: CompareSettings,
): CompareOutcome {
    val masks =
        when (val boxes = maskBoxesOf(settings, answer.result.tree, answer.result.scale)) {
            is MaskBoxes.Resolved -> boxes.boxes
            is MaskBoxes.UnknownTag -> return CompareOutcome.Failed(unknownMaskTag(answer, boxes.tag))
        }
    return compareWithBaseline(captured, settings, masks)
}

private fun baselineFailure(
    baseline: Path,
    read: BaselineRead.Refused,
): CommandFailure {
    val message =
        when (read) {
            is BaselineRead.Unreadable -> CompareRefusalText.unreadableBaseline(baseline, read.reason)
            BaselineRead.Missing -> CompareRefusalText.missingBaseline(baseline)
        }
    return CommandFailure(ExitCode.BAD_USAGE, message)
}

private fun unknownMaskTag(
    answer: AppAnswer<CommandResult.ScreenshotResult>,
    tag: String,
): CommandFailure {
    val tree = answer.result.tree ?: return missingTree(answer.app)
    return CommandFailure(ExitCode.BAD_USAGE, CompareRefusalText.unknownMaskTag(tree.index, answer.app.name, tag))
}

private fun judged(
    captured: CapturedImage,
    settings: CompareSettings,
    comparison: PixelComparison.Compared,
): CompareOutcome {
    if (comparison.matches(settings.tolerance)) return CompareOutcome.Matched(comparison)
    val diffPath = settings.diff ?: defaultDiffPathOf(captured.path)
    val png = pngBytesOf(imageOf(diffImage(captured.image, comparison)))
    return when (val write = writePng(png, diffPath)) {
        is PngWrite.Written -> CompareOutcome.Differed(comparison, write.path)
        is PngWrite.Failed -> CompareOutcome.Failed(unwritableDiff(diffPath, write.reason))
    }
}

private fun defaultDiffPathOf(output: Path): Path {
    val stem = output.fileName.toString().substringBeforeLast(EXTENSION_SEPARATOR)
    return output.resolveSibling("$stem$DIFF_FILE_SUFFIX$PNG_EXTENSION")
}

private fun unwritableDiff(
    path: Path,
    reason: String,
): CommandFailure = CommandFailure(ExitCode.BAD_USAGE, CompareRefusalText.unwritableDiff(absolutePathOf(path), reason))
