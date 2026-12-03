package com.mitsinsar.cdb.agent.tree

import com.mitsinsar.cdb.protocol.tree.UiNode
import com.mitsinsar.cdb.protocol.tree.WindowTree
import javax.accessibility.AccessibleRole

private val passwordRole = roleNameOf(AccessibleRole.PASSWORD_TEXT)
internal const val MASKED_VALUE = "***"

internal fun maskPasswords(node: UiNode): UiNode =
    node.copy(
        value = if (node.role == passwordRole) MASKED_VALUE else node.value,
        children = node.children.map(::maskPasswords),
    )

internal fun maskedLeaf(node: UiNode): UiNode = maskPasswords(node).copy(children = emptyList())

internal fun maskWindow(window: WindowTree): WindowTree = window.copy(root = maskPasswords(window.root))
