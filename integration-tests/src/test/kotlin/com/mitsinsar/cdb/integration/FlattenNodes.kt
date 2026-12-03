package com.mitsinsar.cdb.integration

import com.mitsinsar.cdb.protocol.tree.UiNode

fun flattenNodes(node: UiNode): List<UiNode> = listOf(node) + node.children.flatMap(::flattenNodes)
