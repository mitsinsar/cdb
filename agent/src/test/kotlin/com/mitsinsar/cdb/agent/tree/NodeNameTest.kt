package com.mitsinsar.cdb.agent.tree

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Test
import javax.accessibility.AccessibleRole

class NodeNameTest {
    @Test
    fun `names a compose node by its content descriptions when it has them`() {
        val semantics =
            NodeSemantics.Read(
                listOf("Settings", "Gear"),
                listOf("Label"),
                testTag = null,
                layerKind = null,
            )

        val name = nameOf(semantics, "Label", AccessibleRole.PUSH_BUTTON)

        assertEquals("Settings, Gear", name)
    }

    @Test
    fun `names a compose node by its texts when it has no content description`() {
        val semantics =
            NodeSemantics.Read(
                contentDescriptions = null,
                listOf("Increment", "now"),
                testTag = null,
                layerKind = null,
            )

        val name = nameOf(semantics, "Increment", AccessibleRole.PUSH_BUTTON)

        assertEquals("Increment, now", name)
    }

    @Test
    fun `names a compose node with an empty string when its content description list is empty`() {
        val semantics = NodeSemantics.Read(emptyList(), listOf("Label"), testTag = null, layerKind = null)

        val name = nameOf(semantics, "Label", AccessibleRole.PUSH_BUTTON)

        assertEquals("", name)
    }

    @Test
    fun `gives a compose node no name when it has no content description or text`() {
        val semantics = NodeSemantics.Read(contentDescriptions = null, texts = null, testTag = null, layerKind = null)

        val name = nameOf(semantics, "typed text", AccessibleRole.TEXT)

        assertNull(name)
    }

    @Test
    fun `keeps the accessible name when the compose semantics are unreadable`() {
        val name = nameOf(NodeSemantics.Unreadable, "Count: 0", AccessibleRole.LABEL)

        assertEquals("Count: 0", name)
    }

    @Test
    fun `gives an unreadable compose text field no name`() {
        val name = nameOf(NodeSemantics.Unreadable, "someone@example.com", AccessibleRole.TEXT)

        assertNull(name)
    }

    @Test
    fun `gives an unreadable compose password field no name`() {
        val name = nameOf(NodeSemantics.Unreadable, "•••••••", AccessibleRole.PASSWORD_TEXT)

        assertNull(name)
    }

    @Test
    fun `keeps the accessible name of a node that is not from compose`() {
        val name = nameOf(NodeSemantics.NotCompose, "cdb sample", AccessibleRole.FRAME)

        assertEquals("cdb sample", name)
    }
}
