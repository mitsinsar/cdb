package dev.cdb.agent.tree

import dev.cdb.protocol.tree.UiNode

internal const val PASSWORD_ROLE = "password text"
internal const val MASKED_VALUE = "***"

internal fun maskPasswords(node: UiNode): UiNode =
    node.copy(
        value = if (node.role == PASSWORD_ROLE) MASKED_VALUE else node.value,
        children = node.children.map(::maskPasswords),
    )
