package com.mitsinsar.cdb.agent.tree

import com.mitsinsar.cdb.protocol.tree.NodeState
import org.jetbrains.skiko.SkiaLayer
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test
import javax.accessibility.AccessibleState
import javax.accessibility.AccessibleStateSet
import javax.swing.JPanel
import javax.swing.JTextField

class NodeStatesTest {
    private val focusedAndEnabled = AccessibleStateSet(arrayOf(AccessibleState.FOCUSED, AccessibleState.ENABLED))

    @Test
    fun `keeps the focused state of a swing component`() {
        val states = componentStatesOf(JTextField(), focusedAndEnabled)

        assertEquals(setOf(NodeState.FOCUSED, NodeState.ENABLED), states)
    }

    @Test
    fun `leaves out the focused state of the component compose draws on`() {
        val canvas = JPanel()
        SkiaLayer().add(canvas)

        val states = componentStatesOf(canvas, focusedAndEnabled)

        assertEquals(setOf(NodeState.ENABLED), states)
    }
}
