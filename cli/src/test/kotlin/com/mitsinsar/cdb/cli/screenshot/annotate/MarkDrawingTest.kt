package com.mitsinsar.cdb.cli.screenshot.annotate

import com.mitsinsar.cdb.cli.marks.NumberedNode
import com.mitsinsar.cdb.cli.screenshot.readPng
import com.mitsinsar.cdb.protocol.tree.Bounds
import com.mitsinsar.cdb.protocol.tree.NodeState
import com.mitsinsar.cdb.protocol.tree.UiNode
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test
import java.awt.image.BufferedImage

class MarkDrawingTest {
    @Test
    fun `strokes the box in the mark's colour`() {
        val atOne = drawnImage(whiteImage(), listOf(numbered(1, Bounds(20.0, 40.0, 60.0, 30.0))), scale = 1.0)
        val atTwo = drawnImage(whiteImage(), listOf(numbered(1, Bounds(20.0, 20.0, 60.0, 30.0))), scale = 2.0)

        assertEquals(MARK_COLOURS[0], atOne.getRGB(20, 55))
        assertEquals(MARK_COLOURS[0], atOne.getRGB(79, 55))
        assertEquals(WHITE, atOne.getRGB(50, 55))
        assertEquals(MARK_COLOURS[0], atTwo.getRGB(43, 70))
        assertEquals(WHITE, atTwo.getRGB(44, 70))
    }

    @Test
    fun `leaves the caller's image unchanged`() {
        val image = whiteImage()

        drawMarks(image, listOf(numbered(1, Bounds(20.0, 40.0, 60.0, 30.0))), scale = 1.0)

        assertEquals(WHITE, image.getRGB(20, 55))
    }

    @Test
    fun `draws a label for each number`() {
        val nodes = listOf(numbered(1, Bounds(20.0, 40.0, 60.0, 30.0)), numbered(2, Bounds(120.0, 40.0, 60.0, 30.0)))

        val drawn = drawnImage(whiteImage(), nodes, scale = 1.0)

        assertEquals(MARK_COLOURS[0], drawn.getRGB(20, 39))
        assertEquals(MARK_COLOURS[1], drawn.getRGB(120, 39))
    }

    @Test
    fun `draws nothing outside the image for a box past its edge`() {
        val drawn = drawnImage(whiteImage(), listOf(numbered(1, Bounds(150.0, 50.0, 100.0, 30.0))), scale = 1.0)

        assertEquals(200, drawn.width)
        assertEquals(MARK_COLOURS[0], drawn.getRGB(199, 65))
        assertEquals(WHITE, drawn.getRGB(175, 65))
    }

    private fun drawnImage(
        image: BufferedImage,
        nodes: List<NumberedNode>,
        scale: Double,
    ): BufferedImage {
        val drawing = drawMarks(image, nodes, scale) as MarkDrawing.Drawn
        return requireNotNull(readPng(drawing.png))
    }

    private fun whiteImage(): BufferedImage {
        val image = BufferedImage(200, 100, BufferedImage.TYPE_INT_ARGB)
        image.setRGB(0, 0, 200, 100, IntArray(200 * 100) { WHITE }, 0, 200)
        return image
    }

    private fun numbered(
        number: Int,
        box: Bounds,
    ): NumberedNode {
        val node = UiNode("push button", "Save", null, setOf(NodeState.SHOWING), null, box, null, 0, emptyList())
        return NumberedNode(number, node, box)
    }

    private companion object {
        const val WHITE = 0xFFFFFFFF.toInt()
    }
}
