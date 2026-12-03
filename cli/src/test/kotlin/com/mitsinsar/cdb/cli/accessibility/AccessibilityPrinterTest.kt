package com.mitsinsar.cdb.cli.accessibility

import com.mitsinsar.cdb.protocol.json.toJsonText
import com.mitsinsar.cdb.protocol.tree.UiNodeCodec
import com.mitsinsar.cdb.protocol.tree.WindowTree
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

private const val APP_LABEL = "Notes (pid 101)"

class AccessibilityPrinterTest {
    @Test
    fun `prints findings aligned under their window`() {
        val report = reportOf(auditedWindow(0, "cdb sample", unlabelledButton, unnamedLogo))

        val text = AccessibilityPrinter.text(report, APP_LABEL)

        val expected =
            """
            window 0 "cdb sample"
              unlabelled control  push button 0,193 40x40 enabled showing
              unnamed element     unknown [tag=logo] 0,169 24x24 enabled showing
            1 control has no label. 1 element has no name, which is fine if it is only decorative.
            """.trimIndent()
        assertEquals(expected, text)
    }

    @Test
    fun `leaves out windows with no finding from the text`() {
        val report =
            reportOf(
                auditedWindow(0, "Main", namedButton),
                auditedWindow(1, "Dialog", unlabelledButton, unlabelledButton),
            )

        val text = AccessibilityPrinter.text(report, APP_LABEL)

        val expected =
            """
            window 1 "Dialog"
              unlabelled control  push button 0,193 40x40 enabled showing
              unlabelled control  push button 0,193 40x40 enabled showing
            2 controls have no label.
            """.trimIndent()
        assertEquals(expected, text)
    }

    @Test
    fun `says every control and element has a name when nothing is found`() {
        val report = reportOf(auditedWindow(0, "Main", namedButton))

        val text = AccessibilityPrinter.text(report, APP_LABEL)

        assertEquals("Every control and element in Notes (pid 101) has a name a screen reader can read.", text)
    }

    @Test
    fun `says every control has a label when only elements are found`() {
        val report = reportOf(auditedWindow(0, "Main", unnamedLogo, unnamedLogo))

        val text = AccessibilityPrinter.text(report, APP_LABEL)

        val expected =
            """
            window 0 "Main"
              unnamed element  unknown [tag=logo] 0,169 24x24 enabled showing
              unnamed element  unknown [tag=logo] 0,169 24x24 enabled showing
            Every control has a label. 2 elements have no name, which is fine if they are only decorative.
            """.trimIndent()
        assertEquals(expected, text)
    }

    @Test
    fun `writes every window and the counts as json`() {
        val report = reportOf(auditedWindow(0, "Main", unlabelledButton), auditedWindow(1, "Dialog"))

        val json = AccessibilityPrinter.json(report).toJsonText()

        val node = UiNodeCodec.encodeFlatObject(unlabelledButton).toJsonText()
        val expected =
            """{"windows":[{"index":0,"title":"Main","findings":[{"problem":"unlabelledControl","node":$node}]},""" +
                """{"index":1,"title":"Dialog","findings":[]}],""" +
                """"unlabelledControls":1,"unnamedElements":0,"isComplete":true}"""
        assertEquals(expected, json)
    }

    @Test
    fun `writes is complete false when the tree is partial`() {
        val report = accessibilityReportOf(auditedTree(auditedWindow(0, "Main")).copy(isComplete = false))

        val json = AccessibilityPrinter.json(report).toJsonText()

        val expected =
            """{"windows":[{"index":0,"title":"Main","findings":[]}],""" +
                """"unlabelledControls":0,"unnamedElements":0,"isComplete":false}"""
        assertEquals(expected, json)
    }

    @Test
    fun `writes each finding's node as find does`() {
        val report = reportOf(auditedWindow(0, "Main", unnamedLogo))

        val json = AccessibilityPrinter.json(report).toJsonText()

        val expectedNode =
            """{"role":"unknown","states":["enabled","showing"],""" +
                """"bounds":{"x":0,"y":169,"width":24,"height":24},"testTag":"logo","windowIndex":0,"children":[]}"""
        assertTrue(json.contains(""""problem":"unnamedElement","node":$expectedNode}"""), json)
    }

    private fun reportOf(vararg windows: WindowTree) = accessibilityReportOf(auditedTree(*windows))
}
