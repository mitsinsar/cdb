package com.mitsinsar.cdb.inspector.view

import com.mitsinsar.cdb.inspector.audit.AuditText
import com.mitsinsar.cdb.inspector.audit.LabelProblem
import com.mitsinsar.cdb.inspector.sampleCaptured
import com.mitsinsar.cdb.inspector.sampleNode
import com.mitsinsar.cdb.inspector.sampleWindow
import com.mitsinsar.cdb.inspector.sampleWording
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

    @Test
    fun `sums up the findings as the cli does`() {
        val view = snapshotViewOf(sampleCaptured(tree), sampleWording)

        val expected = "Every control has a label. 1 element has no name, which is fine if it is only decorative."
        assertEquals(expected, view.summary)
    }

    @Test
    fun `says every element is named when nothing is found`() {
        val view = snapshotViewOf(sampleCaptured(sampleWindow(sampleNode("label", name = "Title"))), sampleWording)

        assertEquals("Every control and element in this window has a name a screen reader can read.", view.summary)
    }
}
