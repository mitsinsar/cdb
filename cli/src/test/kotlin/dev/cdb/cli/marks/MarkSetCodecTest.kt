package dev.cdb.cli.marks

import dev.cdb.cli.samplePortFile
import dev.cdb.protocol.DecodeResult
import dev.cdb.protocol.tree.Bounds
import dev.cdb.protocol.tree.NodeState
import dev.cdb.protocol.tree.UiNode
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

        assertEquals("field \"startedAt\" must be a string", (decoded as DecodeResult.Rejected).reason)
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
}
