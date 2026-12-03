package com.mitsinsar.cdb.cli.screenshot.compare

import com.mitsinsar.cdb.cli.AppAnswer
import com.mitsinsar.cdb.cli.CommandFailure
import com.mitsinsar.cdb.cli.ExitCode
import com.mitsinsar.cdb.cli.screenshot.PixelBox
import com.mitsinsar.cdb.cli.screenshot.PixelImage
import com.mitsinsar.cdb.cli.screenshot.PngWrite
import com.mitsinsar.cdb.cli.screenshot.absolutePathOf
import com.mitsinsar.cdb.cli.screenshot.imageOf
import com.mitsinsar.cdb.cli.screenshot.missingTree
import com.mitsinsar.cdb.cli.screenshot.pngBytesOf
import com.mitsinsar.cdb.cli.screenshot.reasonOf
import com.mitsinsar.cdb.cli.screenshot.writePng
import com.mitsinsar.cdb.protocol.response.CommandResult
import java.io.IOException
import java.nio.file.Files
import java.nio.file.Path

internal data class CapturedImage(
    val image: PixelImage,
    val path: Path,
)

internal data class PreparedCompare(
    val settings: CompareSettings,
    val baseline: PixelImage,
)

internal sealed interface BaselineCheck {
    data class Ready(
        val prepared: PreparedCompare,
    ) : BaselineCheck

    data class Refused(
        val failure: CommandFailure,
    ) : BaselineCheck
}

internal sealed interface CompareOutcome {
    sealed interface Finished : CompareOutcome

    data class Matched(
        val comparison: PixelComparison.Compared,
    ) : Finished

    class Differed(
        val comparison: PixelComparison.Compared,
        val diffPath: Path,
        val diffPng: ByteArray,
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
    prepared: PreparedCompare,
    masks: List<PixelBox>,
): CompareOutcome {
    val images = ImagePair(prepared.baseline, captured.image)
    return when (val comparison = comparePixels(images, masks, prepared.settings.threshold)) {
        is PixelComparison.SizeMismatch -> CompareOutcome.SizeMismatch(comparison)
        is PixelComparison.Compared -> judged(captured, prepared.settings, comparison)
    }
}

internal fun checkedBaseline(
    settings: CompareSettings,
    output: Path,
): BaselineCheck {
    sameFileProblemOf(settings, output)?.let { failure -> return BaselineCheck.Refused(failure) }
    return when (val read = readBaseline(settings.baseline)) {
        is BaselineRead.Read -> BaselineCheck.Ready(PreparedCompare(settings, read.image))
        is BaselineRead.Refused -> BaselineCheck.Refused(baselineFailure(settings, read))
    }
}

internal fun compareScreenshot(
    answer: AppAnswer<CommandResult.ScreenshotResult>,
    captured: CapturedImage,
    prepared: PreparedCompare,
): CompareOutcome {
    val masks =
        when (val boxes = maskBoxesOf(prepared.settings, answer.result.tree, answer.result.scale)) {
            is MaskBoxes.Resolved -> boxes.boxes
            is MaskBoxes.UnknownTag -> return CompareOutcome.Failed(unknownMaskTag(answer, boxes.tag))
        }
    return compareWithBaseline(captured, prepared, masks)
}

private fun baselineFailure(
    settings: CompareSettings,
    read: BaselineRead.Refused,
): CommandFailure {
    val message =
        when (read) {
            is BaselineRead.Unreadable -> CompareRefusalText.unreadableBaseline(settings.baseline, read.reason)
            BaselineRead.Missing -> CompareRefusalText.missingBaseline(settings.baseline, settings.names)
        }
    return CommandFailure(ExitCode.BAD_USAGE, message)
}

private fun unknownMaskTag(
    answer: AppAnswer<CommandResult.ScreenshotResult>,
    tag: String,
): CommandFailure {
    val tree = answer.result.tree ?: return missingTree(answer.app)
    val miss = MaskTagMiss(tree.index, answer.app.name, tag)
    return CommandFailure(ExitCode.BAD_USAGE, maskTagMissMessage(miss, answer.result))
}

private fun maskTagMissMessage(
    miss: MaskTagMiss,
    screenshot: CommandResult.ScreenshotResult,
): String {
    if (screenshot.isTreeComplete) return MaskTagMissText.unknownTag(miss)
    return MaskTagMissText.tagNotRead(miss)
}

private fun judged(
    captured: CapturedImage,
    settings: CompareSettings,
    comparison: PixelComparison.Compared,
): CompareOutcome {
    val diffPath = diffPathOf(settings, captured.path)
    if (comparison.matches(settings.tolerance)) return matchedWithoutStaleDiff(comparison, diffPath)
    val png = pngBytesOf(imageOf(diffImage(captured.image, comparison)))
    return when (val write = writePng(png, diffPath)) {
        is PngWrite.Written -> CompareOutcome.Differed(comparison, write.path, png)
        is PngWrite.Failed -> CompareOutcome.Failed(unwritableDiff(diffPath, write.reason))
    }
}

private fun matchedWithoutStaleDiff(
    comparison: PixelComparison.Compared,
    diffPath: Path,
): CompareOutcome =
    try {
        if (Files.isRegularFile(diffPath)) Files.delete(diffPath)
        CompareOutcome.Matched(comparison)
    } catch (error: IOException) {
        CompareOutcome.Failed(
            CommandFailure(ExitCode.BAD_USAGE, CompareRefusalText.staleDiff(absolutePathOf(diffPath), reasonOf(error))),
        )
    }

private fun unwritableDiff(
    path: Path,
    reason: String,
): CommandFailure = CommandFailure(ExitCode.BAD_USAGE, CompareRefusalText.unwritableDiff(absolutePathOf(path), reason))
