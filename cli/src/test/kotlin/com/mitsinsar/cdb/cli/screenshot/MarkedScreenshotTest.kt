package com.mitsinsar.cdb.cli.screenshot

import com.mitsinsar.cdb.cli.marks.MarkSet
import com.mitsinsar.cdb.cli.marks.MarkStore
import com.mitsinsar.cdb.cli.marks.StoredMarks
import com.mitsinsar.cdb.cli.marks.sampleMarkSet
import com.mitsinsar.cdb.cli.screenshot.annotate.MARK_COLOURS
import com.mitsinsar.cdb.client.samplePortFile
import com.mitsinsar.cdb.protocol.discovery.PortFile
import com.mitsinsar.cdb.protocol.tree.Bounds
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test
import java.io.IOException

class MarkedScreenshotTest {
    private val app = samplePortFile(pid = 4812, name = "SampleAppKt")

    @Test
    fun `draws and saves the numbers`() {
        val store = RecordingStore()

        val drawn =
            markScreenshot(
                app,
                markedScreenshotOf(sampleWindow(listOf(sampleElement("Save")))),
            ) as MarkedShot.Drawn

        val saveNote = saveMarks(app, drawn.numbered, store)

        assertEquals(null, saveNote)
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
        val shot = markScreenshot(app, markedScreenshotOf(sampleWindow(emptyList())))

        assertEquals(
            listOf("No element in window 0 of SampleAppKt can be numbered; the picture has no boxes."),
            (shot as MarkedShot.Drawn).notes,
        )
    }

    @Test
    fun `notes the elements past the limit`() {
        val elements = (0 until 160).map { index -> sampleElement("B$index", gridCell(index)) }

        val shot = markScreenshot(app, markedScreenshotOf(sampleWindow(elements)))

        assertEquals(
            listOf("Numbered the first 150 elements; 10 more have no number. Pick a smaller window with -w."),
            (shot as MarkedShot.Drawn).notes,
        )
    }

    @Test
    fun `notes a partial tree`() {
        val partial = markedScreenshotOf(sampleWindow(listOf(sampleElement("Save")))).copy(isTreeComplete = false)

        val shot = markScreenshot(app, partial)

        assertEquals(
            listOf(
                "The tree was too large or the app too busy to read it all in time, so some elements have no number.",
            ),
            (shot as MarkedShot.Drawn).notes,
        )
    }

    @Test
    fun `warns but keeps the picture when the numbers cannot be saved`() {
        val drawn =
            markScreenshot(
                app,
                markedScreenshotOf(sampleWindow(listOf(sampleElement("Save")))),
            ) as MarkedShot.Drawn

        val saveNote = saveMarks(app, drawn.numbered, FailingStore())

        assertEquals(
            "Could not save the numbers of SampleAppKt (pid 4812) (disk full), so --mark will not find them.",
            saveNote,
        )
        assertEquals(200, readPng(drawn.png)?.width)
    }

    @Test
    fun `forgets the previous numbers when the new ones cannot be saved`() {
        val store = FailingStore(previous = sampleMarkSet())
        val drawn =
            markScreenshot(
                app,
                markedScreenshotOf(sampleWindow(listOf(sampleElement("Save")))),
            ) as MarkedShot.Drawn

        saveMarks(app, drawn.numbered, store)

        assertEquals(StoredMarks.None, store.load(app))
    }

    @Test
    fun `warns that the previous numbers may still be used when they cannot be removed`() {
        val drawn =
            markScreenshot(
                app,
                markedScreenshotOf(sampleWindow(listOf(sampleElement("Save")))),
            ) as MarkedShot.Drawn

        val saveNote = saveMarks(app, drawn.numbered, FailingStore(forgetFailure = IOException("read-only")))

        assertEquals(
            "Could not save the numbers of SampleAppKt (pid 4812) (disk full) " +
                "or remove the earlier ones (read-only), so --mark may still use the numbers of an earlier screenshot.",
            saveNote,
        )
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

        override fun forget(app: PortFile) = Unit
    }

    private class FailingStore(
        private var previous: MarkSet? = null,
        private val forgetFailure: IOException? = null,
    ) : MarkStore {
        override fun save(
            app: PortFile,
            marks: MarkSet,
        ): Unit = throw IOException("disk full")

        override fun load(app: PortFile): StoredMarks {
            val marks = previous ?: return StoredMarks.None
            return StoredMarks.Found(marks)
        }

        override fun forget(app: PortFile) {
            if (forgetFailure != null) throw forgetFailure
            previous = null
        }
    }
}
