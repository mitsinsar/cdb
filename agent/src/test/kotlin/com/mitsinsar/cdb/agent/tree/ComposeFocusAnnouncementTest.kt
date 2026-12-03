package com.mitsinsar.cdb.agent.tree

import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import javax.swing.JButton

class ComposeFocusAnnouncementTest {
    @Test
    fun `recognises the element context of compose 1_5`() {
        assertTrue(
            isComposeElementContext("androidx.compose.ui.platform.ComposeAccessible\$ComposeAccessibleComponent"),
        )
    }

    @Test
    fun `recognises the element context of compose 1_6 and later`() {
        val className = "androidx.compose.ui.platform.a11y.ComposeAccessible\$ComposeAccessibleComponent"

        assertTrue(isComposeElementContext(className))
    }

    @Test
    fun `does not take another class's inner context for a compose element context`() {
        assertFalse(isComposeElementContext("javax.swing.JButton\$ComposeAccessibleComponent"))
    }

    @Test
    fun `does not take a swing component's own context for an announcement`() {
        val button = JButton("Save")

        assertFalse(isAnnouncingFocus(button, button.accessibleContext))
    }
}
