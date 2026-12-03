package com.mitsinsar.cdb.agent.input

import com.mitsinsar.cdb.agent.tree.namedNode
import com.mitsinsar.cdb.agent.tree.windowOf
import com.mitsinsar.cdb.protocol.tree.Bounds
import com.mitsinsar.cdb.protocol.tree.NodeState
import com.mitsinsar.cdb.protocol.tree.UiNode
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

private const val TEXT_ROLE = "text"
private const val FIELD_NAME = "Reason"
private const val FIELD_TAG = "reason-field"
private const val QUANTITY_NAME = "Quantity"
private val clickedBounds = Bounds(x = 315.0, y = 153.0, width = 280.0, height = 56.0)
private val movedBounds = clickedBounds.copy(y = 160.0)
private val otherFieldBounds = clickedBounds.copy(y = 300.0)

class FocusedElementTest {
    @Test
    fun `finds a named field focused when it moved on taking focus`() {
        val clicked = field(FIELD_NAME, testTag = null, clickedBounds)
        val focused = focusedNode(clicked.copy(bounds = movedBounds))

        assertTrue(isFocusedElement(listOf(windowOf(focused)), clicked))
    }

    @Test
    fun `finds a tagged field focused when it moved on taking focus`() {
        val clicked = field(name = null, FIELD_TAG, clickedBounds)
        val focused = focusedNode(clicked.copy(bounds = movedBounds))

        assertTrue(isFocusedElement(listOf(windowOf(focused)), clicked))
    }

    @Test
    fun `finds a field focused when its name gained a placeholder in the same place`() {
        val clicked = field(FIELD_NAME, testTag = null, clickedBounds)
        val focused = focusedNode(clicked.copy(name = "$FIELD_NAME, Why remove it?"))

        assertTrue(isFocusedElement(listOf(windowOf(focused)), clicked))
    }

    @Test
    fun `finds nothing focused when another element with the same role has focus`() {
        val clicked = field(FIELD_NAME, testTag = null, clickedBounds)
        val focused = focusedNode(clicked.copy(name = "Comment", bounds = otherFieldBounds))

        assertFalse(isFocusedElement(listOf(windowOf(focused)), clicked))
    }

    @Test
    fun `finds nothing focused when the element has focus in another window`() {
        val clicked = field(FIELD_NAME, testTag = null, clickedBounds)
        val focused = focusedNode(clicked.copy(windowIndex = 1))

        assertFalse(isFocusedElement(listOf(windowOf(focused)), clicked))
    }

    @Test
    fun `finds nothing focused when the element has not taken focus`() {
        val clicked = field(FIELD_NAME, testTag = null, clickedBounds)

        assertFalse(isFocusedElement(listOf(windowOf(clicked)), clicked))
    }

    @Test
    fun `finds nothing focused when another field with the same name has focus`() {
        val clicked = field(QUANTITY_NAME, testTag = null, otherFieldBounds)
        val focused = focusedNode(clicked.copy(bounds = clickedBounds))

        assertFalse(isFocusedElement(listOf(windowOf(focused, clicked)), clicked))
    }

    @Test
    fun `finds a field sharing its name focused when it moved over its clicked place`() {
        val clicked = field(QUANTITY_NAME, testTag = null, clickedBounds)
        val other = field(QUANTITY_NAME, testTag = null, otherFieldBounds)
        val focused = focusedNode(clicked.copy(bounds = movedBounds))

        assertTrue(isFocusedElement(listOf(windowOf(focused, other)), clicked))
    }

    @Test
    fun `finds nothing focused when another field overlaps the clicked one beside its centre`() {
        val clicked = field(FIELD_NAME, testTag = null, clickedBounds)
        val focused = focusedNode(clicked.copy(name = "Comment", bounds = clickedBounds.copy(y = 200.0)))

        assertFalse(isFocusedElement(listOf(windowOf(focused, clicked)), clicked))
    }

    @Test
    fun `compares bounds when the element has neither name nor tag`() {
        val clicked = field(name = null, testTag = null, clickedBounds)
        val focused = focusedNode(clicked.copy(bounds = otherFieldBounds))

        assertFalse(isFocusedElement(listOf(windowOf(focused)), clicked))
    }

    private fun field(
        name: String?,
        testTag: String?,
        bounds: Bounds,
    ): UiNode = namedNode(name, role = TEXT_ROLE).copy(testTag = testTag, bounds = bounds)

    private fun focusedNode(node: UiNode): UiNode = node.copy(states = node.states + NodeState.FOCUSED)
}
