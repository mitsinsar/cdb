package com.mitsinsar.cdb.agent.tree

import com.mitsinsar.cdb.protocol.tree.Bounds
import com.mitsinsar.cdb.protocol.tree.NodeState
import com.mitsinsar.cdb.protocol.tree.UiNode
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

class PasswordMaskingTest {
    @Test
    fun `masks the value of password fields`() {
        val passwordField = node(role = "password text", value = "hunter2")
        val tree = node(role = "panel", value = null, children = listOf(passwordField))

        val masked = maskPasswords(tree)

        assertEquals("***", masked.children.single().value)
    }

    @Test
    fun `keeps the value of other fields`() {
        val textField = node(role = "text", value = "hello")
        val tree = node(role = "panel", value = null, children = listOf(textField))

        val masked = maskPasswords(tree)

        assertEquals(tree, masked)
    }

    private fun node(
        role: String,
        value: String?,
        children: List<UiNode> = emptyList(),
    ): UiNode =
        UiNode(
            role = role,
            name = null,
            description = null,
            states = setOf(NodeState.ENABLED, NodeState.SHOWING),
            value = value,
            bounds = Bounds(x = 0.0, y = 0.0, width = 10.0, height = 10.0),
            testTag = null,
            windowIndex = 0,
            children = children,
        )
}
