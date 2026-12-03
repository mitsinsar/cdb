package com.mitsinsar.cdb.cli.check

import com.mitsinsar.cdb.cli.dump.nodeLine
import com.mitsinsar.cdb.cli.dump.windowLabel
import com.mitsinsar.cdb.protocol.tree.UiNode

internal fun findLines(nodes: List<UiNode>): List<String> =
    nodes.map { node -> "${windowLabel(node.windowIndex)} ${nodeLine(node)}" }

internal fun valueLines(nodes: List<UiNode>): List<String> = nodes.map { node -> node.value.orEmpty() }
