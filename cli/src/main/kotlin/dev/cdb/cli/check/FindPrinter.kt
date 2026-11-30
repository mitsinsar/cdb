package dev.cdb.cli.check

import dev.cdb.cli.dump.nodeLine
import dev.cdb.cli.dump.windowLabel
import dev.cdb.protocol.tree.UiNode

internal fun findLines(nodes: List<UiNode>): List<String> =
    nodes.map { node -> "${windowLabel(node.windowIndex)} ${nodeLine(node)}" }

internal fun valueLines(nodes: List<UiNode>): List<String> = nodes.map { node -> node.value.orEmpty() }
