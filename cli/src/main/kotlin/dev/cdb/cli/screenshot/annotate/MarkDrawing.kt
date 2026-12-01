package dev.cdb.cli.screenshot.annotate

import dev.cdb.cli.marks.NumberedNode
import dev.cdb.cli.screenshot.PixelBox
import dev.cdb.cli.screenshot.pixelBoxOf
import dev.cdb.cli.screenshot.pngBytesOf
import java.awt.AWTError
import java.awt.Color
import java.awt.Font
import java.awt.FontMetrics
import java.awt.Graphics2D
import java.awt.RenderingHints
import java.awt.image.BufferedImage
import kotlin.math.max
import kotlin.math.roundToInt

internal sealed interface MarkDrawing {
    class Drawn(
        val png: ByteArray,
    ) : MarkDrawing

    data class NoFont(
        val reason: String,
    ) : MarkDrawing
}

private data class BoxedMark(
    val number: Int,
    val box: PixelBox,
)

private data class Sheet(
    val graphics: Graphics2D,
    val width: Int,
    val height: Int,
)

internal fun drawMarks(
    image: BufferedImage,
    nodes: List<NumberedNode>,
    scale: Double,
): MarkDrawing {
    val canvas =
        try {
            drawnCopyOf(image, nodes, scale)
        } catch (error: AWTError) {
            return MarkDrawing.NoFont(reasonOf(error))
        } catch (error: InternalError) {
            return MarkDrawing.NoFont(reasonOf(error))
        } catch (error: UnsatisfiedLinkError) {
            return MarkDrawing.NoFont(reasonOf(error))
        }
    return MarkDrawing.Drawn(pngBytesOf(canvas))
}

private fun drawnCopyOf(
    image: BufferedImage,
    nodes: List<NumberedNode>,
    scale: Double,
): BufferedImage {
    val canvas = BufferedImage(image.width, image.height, BufferedImage.TYPE_INT_ARGB)
    val graphics = canvas.createGraphics()
    try {
        graphics.drawImage(image, 0, 0, null)
        drawOn(Sheet(graphics, canvas.width, canvas.height), boxedMarksOf(nodes, scale, canvas), scale)
    } finally {
        graphics.dispose()
    }
    return canvas
}

private fun boxedMarksOf(
    nodes: List<NumberedNode>,
    scale: Double,
    canvas: BufferedImage,
): List<BoxedMark> =
    nodes.mapNotNull { numbered ->
        pixelBoxOf(numbered.visibleBox, scale)
            .clippedTo(canvas.width, canvas.height)
            ?.let { box -> BoxedMark(numbered.number, box) }
    }

private fun drawOn(
    sheet: Sheet,
    marks: List<BoxedMark>,
    scale: Double,
) {
    val graphics = sheet.graphics
    val thickness = max(1, (MARK_STROKE * scale).roundToInt())
    marks.forEach { mark -> strokeBox(graphics, mark, thickness) }
    graphics.font = Font(Font.SANS_SERIF, Font.BOLD, max(1, (MARK_LABEL_TEXT_SIZE * scale).roundToInt()))
    graphics.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON)
    val padding = (MARK_LABEL_PADDING * scale).roundToInt()
    val requests = marks.map { mark -> labelRequestOf(mark, graphics.fontMetrics, padding) }
    val labels = placeLabels(requests, sheet.width, sheet.height)
    marks.zip(labels) { mark, label -> BoxedMark(mark.number, label) }.forEach { label ->
        drawLabel(graphics, label, padding)
    }
}

private fun strokeBox(
    graphics: Graphics2D,
    mark: BoxedMark,
    thickness: Int,
) {
    val box = mark.box
    graphics.color = Color(markColourOf(mark.number), true)
    graphics.fillRect(box.x, box.y, box.width, thickness)
    graphics.fillRect(box.x, box.bottom - thickness, box.width, thickness)
    graphics.fillRect(box.x, box.y, thickness, box.height)
    graphics.fillRect(box.right - thickness, box.y, thickness, box.height)
}

private fun labelRequestOf(
    mark: BoxedMark,
    metrics: FontMetrics,
    padding: Int,
): LabelRequest =
    LabelRequest(
        box = mark.box,
        width = metrics.stringWidth(mark.number.toString()) + 2 * padding,
        height = metrics.ascent + metrics.descent + 2 * padding,
    )

private fun drawLabel(
    graphics: Graphics2D,
    label: BoxedMark,
    padding: Int,
) {
    val box = label.box
    graphics.color = Color(markColourOf(label.number), true)
    graphics.fillRect(box.x, box.y, box.width, box.height)
    graphics.color = Color(MARK_LABEL_TEXT_COLOUR, true)
    graphics.drawString(label.number.toString(), box.x + padding, box.y + padding + graphics.fontMetrics.ascent)
}

private fun reasonOf(error: Throwable): String = error.message ?: error.javaClass.simpleName
