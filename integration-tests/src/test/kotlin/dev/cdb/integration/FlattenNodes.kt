package dev.cdb.integration

import dev.cdb.protocol.tree.UiNode

fun flattenNodes(node: UiNode): List<UiNode> = listOf(node) + node.children.flatMap(::flattenNodes)
