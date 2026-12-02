package dev.cdb.inspector.view

import dev.cdb.inspector.audit.AuditText
import dev.cdb.inspector.audit.LabelProblem
import dev.cdb.inspector.sampleCaptured
import dev.cdb.inspector.sampleNode
import dev.cdb.inspector.sampleWindow
import dev.cdb.inspector.sampleWording
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

class SnapshotViewTest {
    private val tree = sampleWindow(sampleNode("label", name = "Title"), sampleNode("unknown"))

    @Test
    fun `marks rows that have a finding`() {
        val view = snapshotViewOf(sampleCaptured(tree), sampleWording)

        assertEquals(listOf(null, null, LabelProblem.UNNAMED_ELEMENT), view.rows.map { row -> row.problem })
    }

    @Test
    fun `lists findings with their row ids and sentences`() {
        val view = snapshotViewOf(sampleCaptured(tree), sampleWording)

        assertEquals(listOf(FindingRow(2, LabelProblem.UNNAMED_ELEMENT, AuditText.UNNAMED_ELEMENT)), view.findings)
    }
}
