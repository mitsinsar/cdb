package com.mitsinsar.cdb.agent.input

import org.jetbrains.skiko.SkiaLayer
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import javax.swing.JPanel
import javax.swing.JTextField

class SwingFocusTest {
    @Test
    fun `counts a swing field as focused when it is its window's most recent focus owner`() {
        val field = JTextField()

        assertTrue(hasTakenSwingFocus(field, field))
    }

    @Test
    fun `does not count a swing field as focused when another component owns the focus`() {
        val field = JTextField()
        val otherField = JTextField()

        assertFalse(hasTakenSwingFocus(field, otherField))
    }

    @Test
    fun `does not count a swing field as focused when the window has no focus owner`() {
        val field = JTextField()

        assertFalse(hasTakenSwingFocus(field, null))
    }

    @Test
    fun `does not count the component compose draws on as a focused swing field`() {
        val canvas = JPanel()
        SkiaLayer().add(canvas)

        assertFalse(hasTakenSwingFocus(canvas, canvas))
    }
}
