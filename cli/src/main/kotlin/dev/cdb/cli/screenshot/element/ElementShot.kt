package dev.cdb.cli.screenshot.element

import dev.cdb.cli.CommandFailure
import dev.cdb.cli.CommandRunner
import dev.cdb.cli.ExitCode
import dev.cdb.cli.dump.windowHeader
import dev.cdb.cli.marks.MarkStore
import dev.cdb.cli.screenshot.PixelBox
import dev.cdb.cli.screenshot.PngSave
import dev.cdb.cli.screenshot.decodePng
import dev.cdb.cli.screenshot.invalidImage
import dev.cdb.cli.screenshot.missingTree
import dev.cdb.cli.screenshot.notPng
import dev.cdb.cli.screenshot.pngBytesOf
import dev.cdb.cli.screenshot.readPng
import dev.cdb.cli.screenshot.savePng
import dev.cdb.protocol.request.isMarkedElement
import dev.cdb.protocol.response.CommandResult
import dev.cdb.protocol.tree.PlacedNode
import dev.cdb.protocol.tree.UiNode
import dev.cdb.protocol.tree.WindowTree
import dev.cdb.protocol.tree.placedNodesOf
import java.nio.file.Path

internal class ElementPicture(
    val png: ByteArray,
    val crop: PixelBox,
)

internal class CroppedElement(
    val picture: ElementPicture,
    val result: CommandResult.ScreenshotResult,
    val element: UiNode,
)

internal sealed interface ElementShotOutcome {
    class Cropped(
        val cropped: CroppedElement,
    ) : ElementShotOutcome

    data class Failed(
        val failure: CommandFailure,
    ) : ElementShotOutcome
}

internal fun takeElementShot(
    request: ElementShotRequest,
    runner: CommandRunner,
    marks: MarkStore,
): ElementShotOutcome =
    when (val capture = captureElement(request, runner, marks)) {
        is ElementCapture.Failed -> ElementShotOutcome.Failed(capture.failure)
        is ElementCapture.Captured -> cropCaptured(capture)
    }

private data class PlacedInWindow(
    val placed: PlacedNode,
    val window: WindowTree,
)

private fun cropCaptured(capture: ElementCapture.Captured): ElementShotOutcome {
    val tree = capture.answer.result.tree ?: return failed(missingTree(capture.answer.app))
    val placed =
        placedNodesOf(tree).firstOrNull { node -> isMarkedElement(node.node, capture.element) }
            ?: return failed(checkFailed(ElementShotText.moved(capture.element)))
    return cropPlaced(capture, PlacedInWindow(placed, tree))
}

private fun cropPlaced(
    capture: ElementCapture.Captured,
    found: PlacedInWindow,
): ElementShotOutcome {
    val app = capture.answer.app
    val result = capture.answer.result
    val png = decodePng(result.pngBase64) ?: return failed(invalidImage(app))
    val image = readPng(png) ?: return failed(notPng(app))
    val box =
        cropBoxOf(found.placed.visiblePart, result.scale, PixelSize(image.width, image.height))
            ?: return failed(checkFailed(ElementShotText.notVisible(capture.element, windowHeader(found.window))))
    val element = found.placed.node.copy(children = emptyList())
    val cropped = CroppedElement(ElementPicture(pngBytesOf(croppedImage(image, box)), box), result, element)
    return ElementShotOutcome.Cropped(cropped)
}

private fun checkFailed(message: String): CommandFailure = CommandFailure(ExitCode.CHECK_FAILED, message)

private fun failed(failure: CommandFailure): ElementShotOutcome = ElementShotOutcome.Failed(failure)

internal sealed interface ElementSave {
    class Saved(
        val path: Path,
        val cropped: CroppedElement,
    ) : ElementSave

    data class Failed(
        val failure: CommandFailure,
    ) : ElementSave
}

internal fun saveElementShot(
    outcome: ElementShotOutcome,
    output: Path,
): ElementSave {
    val cropped =
        when (outcome) {
            is ElementShotOutcome.Failed -> return ElementSave.Failed(outcome.failure)
            is ElementShotOutcome.Cropped -> outcome.cropped
        }
    return when (val saved = savePng(cropped.picture.png, output)) {
        is PngSave.Saved -> ElementSave.Saved(saved.path, cropped)
        is PngSave.Failed -> ElementSave.Failed(saved.failure)
    }
}
