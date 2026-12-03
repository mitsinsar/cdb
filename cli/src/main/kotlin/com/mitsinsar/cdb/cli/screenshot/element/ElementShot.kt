package com.mitsinsar.cdb.cli.screenshot.element

import com.mitsinsar.cdb.cli.CommandFailure
import com.mitsinsar.cdb.cli.CommandRunner
import com.mitsinsar.cdb.cli.ExitCode
import com.mitsinsar.cdb.cli.dump.windowHeader
import com.mitsinsar.cdb.cli.marks.MarkStore
import com.mitsinsar.cdb.cli.screenshot.PixelBox
import com.mitsinsar.cdb.cli.screenshot.decodePng
import com.mitsinsar.cdb.cli.screenshot.invalidImage
import com.mitsinsar.cdb.cli.screenshot.missingTree
import com.mitsinsar.cdb.cli.screenshot.notPng
import com.mitsinsar.cdb.cli.screenshot.pngBytesOf
import com.mitsinsar.cdb.cli.screenshot.readPng
import com.mitsinsar.cdb.protocol.request.isMarkedElement
import com.mitsinsar.cdb.protocol.response.CommandResult
import com.mitsinsar.cdb.protocol.tree.PlacedNode
import com.mitsinsar.cdb.protocol.tree.UiNode
import com.mitsinsar.cdb.protocol.tree.WindowTree
import com.mitsinsar.cdb.protocol.tree.placedNodesOf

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
