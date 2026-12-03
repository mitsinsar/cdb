package com.mitsinsar.cdb.inspector.audit

import com.mitsinsar.cdb.inspector.sampleNode
import com.mitsinsar.cdb.inspector.sampleWindow
import com.mitsinsar.cdb.protocol.tree.Bounds
import com.mitsinsar.cdb.protocol.tree.NodeState
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.ValueSource

private val belowThePane = Bounds(x = 10.0, y = 200.0, width = 40.0, height = 30.0)
private val scrolledOut = setOf(NodeState.ENABLED, NodeState.SCROLLED_OUT)

class LabelAuditTest {
    @Test
    fun `reports a showing push button with no name as an unlabelled control`() {
        val button = sampleNode("push button")

        val findings = auditLabels(sampleWindow(button))

        assertEquals(listOf(LabelFinding(LabelProblem.UNLABELLED_CONTROL, button, listOf(0))), findings)
    }

    @ParameterizedTest
    @ValueSource(
        strings = [
            "push button", "toggle button", "check box", "radio button", "text", "password text",
            "combo box", "slider", "spin box", "menu item", "page tab", "hyperlink",
        ],
    )
    fun `reports each control role with no name`(role: String) {
        val control = sampleNode(role, name = " ")

        val findings = auditLabels(sampleWindow(control))

        assertEquals(listOf(LabelProblem.UNLABELLED_CONTROL), findings.map { finding -> finding.problem })
    }

    @Test
    fun `does not count a test tag as a name`() {
        val tagged = sampleNode("push button").copy(testTag = "save")

        val findings = auditLabels(sampleWindow(tagged))

        assertEquals(listOf(LabelProblem.UNLABELLED_CONTROL), findings.map { finding -> finding.problem })
    }

    @Test
    fun `does not count a description as a name`() {
        val described = sampleNode("push button").copy(description = "Saves the file")

        val findings = auditLabels(sampleWindow(described))

        assertEquals(listOf(LabelProblem.UNLABELLED_CONTROL), findings.map { finding -> finding.problem })
    }

    @Test
    fun `does not report a named control`() {
        val findings = auditLabels(sampleWindow(sampleNode("push button", name = "Save")))

        assertEquals(emptyList<LabelFinding>(), findings)
    }

    @Test
    fun `does not report a scroll pane`() {
        val scrollPane = sampleNode("scroll pane", children = listOf(sampleNode("label", name = "Row 1")))

        val findings = auditLabels(sampleWindow(scrollPane))

        assertEquals(emptyList<LabelFinding>(), findings)
    }

    @Test
    fun `skips nodes that are not showing`() {
        val hidden = sampleNode("push button").copy(states = setOf(NodeState.ENABLED))

        val findings = auditLabels(sampleWindow(hidden))

        assertEquals(emptyList<LabelFinding>(), findings)
    }

    @Test
    fun `reports a control its scroll pane has scrolled out of view`() {
        val below = sampleNode("push button").copy(states = scrolledOut, bounds = belowThePane)
        val pane = sampleNode("scroll pane", children = listOf(below))

        val findings = auditLabels(sampleWindow(pane))

        assertEquals(listOf(LabelFinding(LabelProblem.UNLABELLED_CONTROL, below, listOf(0, 0))), findings)
    }

    @Test
    fun `skips a hidden control inside a row its scroll pane has scrolled out of view`() {
        val hidden = sampleNode("push button").copy(states = setOf(NodeState.ENABLED), bounds = belowThePane)
        val row = sampleNode("panel", name = "Row 36", children = listOf(hidden))
        val pane = sampleNode("scroll pane", children = listOf(row.copy(states = scrolledOut, bounds = belowThePane)))

        val findings = auditLabels(sampleWindow(pane))

        assertEquals(emptyList<LabelFinding>(), findings)
    }

    @Test
    fun `skips a control that is not showing though its scroll pane shows it`() {
        val hidden = sampleNode("push button").copy(states = setOf(NodeState.ENABLED))
        val pane = sampleNode("scroll pane", children = listOf(hidden))

        val findings = auditLabels(sampleWindow(pane))

        assertEquals(emptyList<LabelFinding>(), findings)
    }

    @Test
    fun `reports a showing leaf with no name as an unnamed element`() {
        val image = sampleNode("unknown")

        val findings = auditLabels(sampleWindow(image))

        assertEquals(listOf(LabelFinding(LabelProblem.UNNAMED_ELEMENT, image, listOf(0))), findings)
    }

    @Test
    fun `does not report a parent with no name`() {
        val group = sampleNode("panel", children = listOf(sampleNode("label", name = "Title")))

        val findings = auditLabels(sampleWindow(group))

        assertEquals(emptyList<LabelFinding>(), findings)
    }

    @Test
    fun `skips window level roles`() {
        val findings = auditLabels(sampleWindow(sampleNode("root pane"), sampleNode("glass pane")))

        assertEquals(emptyList<LabelFinding>(), findings)
    }

    @Test
    fun `skips a leaf with no area`() {
        val empty = sampleNode("unknown").copy(bounds = sampleNode("unknown").bounds.copy(width = 0.0))

        val findings = auditLabels(sampleWindow(empty))

        assertEquals(emptyList<LabelFinding>(), findings)
    }

    @Test
    fun `lists findings in tree order with their paths`() {
        val image = sampleNode("unknown")
        val button = sampleNode("push button")
        val panel = sampleNode("panel", children = listOf(sampleNode("label", name = "Title"), button))

        val findings = auditLabels(sampleWindow(panel, image))

        val expected =
            listOf(
                LabelFinding(LabelProblem.UNLABELLED_CONTROL, button, listOf(0, 1)),
                LabelFinding(LabelProblem.UNNAMED_ELEMENT, image, listOf(1)),
            )
        assertEquals(expected, findings)
    }

    @Test
    fun `keeps no children in a finding's node`() {
        val button = sampleNode("push button", children = listOf(sampleNode("unknown", name = "Icon")))

        val findings = auditLabels(sampleWindow(button))

        assertEquals(listOf(button.copy(children = emptyList())), findings.map { finding -> finding.node })
    }
}
