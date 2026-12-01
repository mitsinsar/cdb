package dev.cdb.cli.screenshot

import dev.cdb.cli.marks.MarkSet
import dev.cdb.cli.marks.MarkStore
import dev.cdb.cli.marks.StoredMarks
import dev.cdb.cli.samplePortFile
import dev.cdb.cli.screenshot.annotate.MARK_COLOURS
import dev.cdb.protocol.discovery.PortFile
import dev.cdb.protocol.tree.Bounds
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test
import java.io.IOException

class MarkedScreenshotTest {
    private val app = samplePortFile(pid = 4812, name = "SampleAppKt")

    @Test
    fun `draws and saves the numbers`() {
        val store = RecordingStore()

        val shot = markScreenshot(app, markedScreenshotOf(sampleWindow(listOf(sampleElement("Save")))), store)

        val drawn = shot as MarkedShot.Drawn
        assertEquals(
            listOf(1),
            drawn.numbered.choice.nodes
                .map { numbered -> numbered.number },
        )
        assertEquals(listOf(drawn.numbered.choice.toMarkSet(window = 0)), store.saved)
        assertEquals(MARK_COLOURS[0], readPng(drawn.png)?.getRGB(20, 40))
        assertEquals(emptyList<String>(), drawn.notes)
    }

    @Test
    fun `notes a window with nothing to number`() {
        val shot = markScreenshot(app, markedScreenshotOf(sampleWindow(emptyList())), RecordingStore())

        assertEquals(
            listOf("No element in window 0 of SampleAppKt can be numbered; the picture has no boxes."),
            (shot as MarkedShot.Drawn).notes,
        )
    }

    @Test
    fun `notes the elements past the limit`() {
        val elements = (0 until 160).map { index -> sampleElement("B$index", gridCell(index)) }

        val shot = markScreenshot(app, markedScreenshotOf(sampleWindow(elements)), RecordingStore())

        assertEquals(
            listOf("Numbered the first 150 elements; 10 more have no number. Pick a smaller window with -w."),
            (shot as MarkedShot.Drawn).notes,
        )
    }

    @Test
    fun `notes a partial tree`() {
        val partial = markedScreenshotOf(sampleWindow(listOf(sampleElement("Save")))).copy(isTreeComplete = false)

        val shot = markScreenshot(app, partial, RecordingStore())

        assertEquals(
            listOf(
                "The tree was too large or the app too busy to read it all in time, so some elements have no number.",
            ),
            (shot as MarkedShot.Drawn).notes,
        )
    }

    @Test
    fun `warns but keeps the picture when the numbers cannot be saved`() {
        val shot = markScreenshot(app, markedScreenshotOf(sampleWindow(listOf(sampleElement("Save")))), FailingStore())

        val drawn = shot as MarkedShot.Drawn
        assertEquals(
            listOf("Could not save the numbers of SampleAppKt (pid 4812) (disk full), so --mark will not find them."),
            drawn.notes,
        )
        assertEquals(200, readPng(drawn.png)?.width)
    }

    private fun gridCell(index: Int): Bounds = Bounds((index % 20) * 5.0, (index / 20) * 5.0, 5.0, 5.0)

    private class RecordingStore : MarkStore {
        val saved = mutableListOf<MarkSet>()

        override fun save(
            app: PortFile,
            marks: MarkSet,
        ) {
            saved += marks
        }

        override fun load(app: PortFile): StoredMarks = StoredMarks.None
    }

    private class FailingStore : MarkStore {
        override fun save(
            app: PortFile,
            marks: MarkSet,
        ): Unit = throw IOException("disk full")

        override fun load(app: PortFile): StoredMarks = StoredMarks.None
    }
}
