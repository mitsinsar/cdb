package com.mitsinsar.cdb.cli.screenshot.compare

import com.mitsinsar.cdb.cli.screenshot.CLI_COMPARE_OPTION_NAMES
import com.mitsinsar.cdb.cli.screenshot.PixelBox
import com.mitsinsar.cdb.cli.screenshot.sampleElement
import com.mitsinsar.cdb.cli.screenshot.sampleWindow
import com.mitsinsar.cdb.protocol.tree.Bounds
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test
import java.nio.file.Path

class MaskBoxesTest {
    @Test
    fun `scales a mask to pixels`() {
        val boxes = maskBoxesOf(settingsWith(masks = listOf(Bounds(1.0, 2.0, 3.0, 4.0))), tree = null, scale = 2.0)

        assertEquals(MaskBoxes.Resolved(listOf(PixelBox(x = 2, y = 4, width = 6, height = 8))), boxes)
    }

    @Test
    fun `masks every element with the tag`() {
        val inner = sampleElement("Time", Bounds(20.0, 0.0, 10.0, 5.0)).copy(testTag = "clock")
        val outer =
            sampleElement("Clock", Bounds(0.0, 0.0, 10.0, 5.0)).copy(testTag = "clock", children = listOf(inner))
        val other = sampleElement("Save").copy(testTag = "save")

        val boxes = maskBoxesOf(settingsWith(tags = listOf("clock")), sampleWindow(listOf(outer, other)), scale = 1.0)

        val expected =
            listOf(PixelBox(x = 0, y = 0, width = 10, height = 5), PixelBox(x = 20, y = 0, width = 10, height = 5))
        assertEquals(MaskBoxes.Resolved(expected), boxes)
    }

    @Test
    fun `reports a tag no element has`() {
        val tree = sampleWindow(listOf(sampleElement("Save").copy(testTag = "save")))

        val boxes = maskBoxesOf(settingsWith(tags = listOf("save", "clock")), tree, scale = 1.0)

        assertEquals(MaskBoxes.UnknownTag("clock"), boxes)
    }

    private fun settingsWith(
        masks: List<Bounds> = emptyList(),
        tags: List<String> = emptyList(),
    ): CompareSettings =
        CompareSettings(
            baseline = Path.of("baseline.png"),
            diff = null,
            threshold = DEFAULT_COMPARE_THRESHOLD,
            tolerance = DEFAULT_COMPARE_TOLERANCE,
            masks = masks,
            maskTags = tags,
            names = CLI_COMPARE_OPTION_NAMES,
        )
}
