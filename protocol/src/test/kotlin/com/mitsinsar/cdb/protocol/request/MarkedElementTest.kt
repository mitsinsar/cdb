package com.mitsinsar.cdb.protocol.request

import com.mitsinsar.cdb.protocol.tree.Bounds
import com.mitsinsar.cdb.protocol.tree.NodeState
import com.mitsinsar.cdb.protocol.tree.UiNode
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

private const val WITHIN_TOLERANCE = 0.6
private const val BEYOND_TOLERANCE = 2.0

class MarkedElementTest {
    private val saveBounds = Bounds(x = 10.0, y = 10.0, width = 100.0, height = 40.0)
    private val save =
        UiNode(
            role = "push button",
            name = "Save",
            description = null,
            states = setOf(NodeState.ENABLED, NodeState.SHOWING),
            value = null,
            bounds = saveBounds,
            testTag = "save",
            windowIndex = 0,
            children = emptyList(),
        )
    private val saveElement = MarkedElement("push button", "Save", "save", 0, saveBounds)

    @Test
    fun `matches the same element`() {
        assertTrue(isMarkedElement(save, saveElement))
    }

    @Test
    fun `matches a role in another case`() {
        assertTrue(isMarkedElement(save.copy(role = "Push Button"), saveElement))
    }

    @Test
    fun `does not match another name`() {
        assertFalse(isMarkedElement(save.copy(name = "Cancel"), saveElement))
    }

    @Test
    fun `does not match another tag`() {
        assertFalse(isMarkedElement(save.copy(testTag = "cancel"), saveElement))
    }

    @Test
    fun `does not match another window`() {
        assertFalse(isMarkedElement(save.copy(windowIndex = 1), saveElement))
    }

    @Test
    fun `matches bounds within the tolerance`() {
        val moved = save.copy(bounds = saveBounds.copy(x = saveBounds.x + WITHIN_TOLERANCE))

        assertTrue(isMarkedElement(moved, saveElement))
    }

    @Test
    fun `does not match bounds beyond the tolerance`() {
        val moved = save.copy(bounds = saveBounds.copy(width = saveBounds.width + BEYOND_TOLERANCE))

        assertFalse(isMarkedElement(moved, saveElement))
    }

    @Test
    fun `builds a marked element from a node`() {
        assertEquals(saveElement, markedElementOf(save))
    }
}
