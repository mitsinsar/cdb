package com.mitsinsar.cdb.cli.marks

import com.mitsinsar.cdb.client.samplePortFile
import com.mitsinsar.cdb.protocol.DecodeResult
import com.mitsinsar.cdb.protocol.tree.Bounds
import com.mitsinsar.cdb.protocol.tree.NodeState
import com.mitsinsar.cdb.protocol.tree.UiNode
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import java.time.Instant

class MarkSetCodecTest {
    private val app = samplePortFile(pid = 4812, name = "SampleAppKt")
    private val takenAt = Instant.parse("2026-12-01T10:00:00Z")

    @Test
    fun `round trips a mark set`() {
        val text = MarkSetCodec.encode(app, sampleMarkSet(), takenAt)

        val decoded = MarkSetCodec.decode(text)

        assertEquals(DecodeResult.Decoded(StoredMarkFile(4812, app.startedAt, sampleMarkSet())), decoded)
    }

    @Test
    fun `rejects another version`() {
        val text = MarkSetCodec.encode(app, sampleMarkSet(), takenAt).replace("\"version\":1", "\"version\":2")

        val decoded = MarkSetCodec.decode(text)

        assertTrue((decoded as DecodeResult.Rejected).reason.contains("version is 2"))
    }

    @Test
    fun `names a missing field`() {
        val text = MarkSetCodec.encode(app, sampleMarkSet(), takenAt).replace("\"startedAt\"", "\"begunAt\"")

        val decoded = MarkSetCodec.decode(text)

        assertEquals("field \"startedAt\" must be present", (decoded as DecodeResult.Rejected).reason)
    }

    @Test
    fun `stores no value or states`() {
        val box = Bounds(0.0, 233.0, 280.0, 56.0)
        val password =
            UiNode("password text", "Password", null, setOf(NodeState.SHOWING), "***", box, null, 0, emptyList())
        val marks = MarkChoice(listOf(NumberedNode(1, password, box)), unnumberedCount = 0).toMarkSet(window = 0)

        val text = MarkSetCodec.encode(app, marks, takenAt)

        assertFalse(text.contains("value"))
        assertFalse(text.contains("***"))
        assertFalse(text.contains("states"))
    }

    @Test
    fun `rejects a number below one`() {
        val text = encodedSample().replace("\"number\":1", "\"number\":0")

        assertEquals("field \"number\" must be 1 or more", rejectionOf(text))
    }

    @Test
    fun `rejects a repeated number`() {
        val text = encodedSample().replace("\"number\":2", "\"number\":1")

        assertEquals("field \"number\" must be unique, but 1 appears more than once", rejectionOf(text))
    }

    @Test
    fun `rejects a blank role`() {
        val text = encodedSample().replace("\"role\":\"text\"", "\"role\":\" \"")

        assertEquals("field \"role\" must be a non-blank string", rejectionOf(text))
    }

    @Test
    fun `rejects a window that does not fit an int`() {
        val text = encodedSample().replace("\"window\":0", "\"window\":4294967296")

        assertEquals("field \"window\" must be an integer from -2147483648 to 2147483647", rejectionOf(text))
    }

    @Test
    fun `rejects a window index that does not fit an int`() {
        val text = encodedSample().replace("\"windowIndex\":0", "\"windowIndex\":-4294967296")

        assertEquals("field \"windowIndex\" must be an integer from -2147483648 to 2147483647", rejectionOf(text))
    }

    @Test
    fun `rejects a negative width`() {
        val text = encodedSample().replace("\"width\":101", "\"width\":-101")

        assertEquals("field \"width\" must be 0 or more", rejectionOf(text))
    }

    @Test
    fun `rejects a negative height`() {
        val text = encodedSample().replace("\"height\":36", "\"height\":-36")

        assertEquals("field \"height\" must be 0 or more", rejectionOf(text))
    }

    private fun encodedSample(): String = MarkSetCodec.encode(app, sampleMarkSet(), takenAt)

    private fun rejectionOf(text: String): String = (MarkSetCodec.decode(text) as DecodeResult.Rejected).reason
}
