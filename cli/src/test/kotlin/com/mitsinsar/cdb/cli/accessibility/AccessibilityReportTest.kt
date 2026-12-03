package com.mitsinsar.cdb.cli.accessibility

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Test

class AccessibilityReportTest {
    @Test
    fun `audits every window of the tree`() {
        val main = auditedWindow(0, "Main", unlabelledButton)
        val dialog = auditedWindow(1, "Dialog", namedButton)

        val report = accessibilityReportOf(auditedTree(main, dialog))

        assertEquals(listOf(main, dialog), report.windows.map { audited -> audited.window })
        assertEquals(listOf(1, 0), report.windows.map { audited -> audited.findings.size })
    }

    @Test
    fun `counts unlabelled controls and unnamed elements`() {
        val main = auditedWindow(0, "Main", unlabelledButton, unnamedLogo)
        val dialog = auditedWindow(1, "Dialog", unlabelledButton)

        val report = accessibilityReportOf(auditedTree(main, dialog))

        assertEquals(2 to 1, report.unlabelledControlCount() to report.unnamedElementCount())
    }

    @Test
    fun `carries the tree's completeness`() {
        val partial = auditedTree(auditedWindow(0, "Main")).copy(isComplete = false)

        val report = accessibilityReportOf(partial)

        assertFalse(report.isComplete)
    }
}
