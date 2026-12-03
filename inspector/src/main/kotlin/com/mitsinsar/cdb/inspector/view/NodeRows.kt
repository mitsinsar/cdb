package com.mitsinsar.cdb.inspector.view

import com.mitsinsar.cdb.inspector.NodeWording
import com.mitsinsar.cdb.inspector.audit.LabelProblem
import com.mitsinsar.cdb.protocol.tree.NodeState
import com.mitsinsar.cdb.protocol.tree.PlacedNode
import com.mitsinsar.cdb.protocol.tree.WindowTree
import com.mitsinsar.cdb.protocol.tree.hasArea
import com.mitsinsar.cdb.protocol.tree.placedNodesOf

internal data class NodeRow(
    val id: Int,
    val path: String,
    val depth: Int,
    val line: String,
    val isShowing: Boolean,
    val area: Area?,
    val problem: LabelProblem?,
    val properties: List<Pair<String, String>>,
)

internal data class RowContext(
    val image: ImageSize,
    val wording: NodeWording,
    val problems: Map<List<Int>, LabelProblem>,
)

internal fun nodeRowsOf(
    tree: WindowTree,
    context: RowContext,
): List<NodeRow> = placedNodesOf(tree).mapIndexed { id, placed -> nodeRowOf(id, placed, context) }

private fun nodeRowOf(
    id: Int,
    placed: PlacedNode,
    context: RowContext,
): NodeRow =
    NodeRow(
        id = id,
        path = pathText(placed.path),
        depth = placed.path.size,
        line = context.wording.line(placed.node),
        isShowing = NodeState.SHOWING in placed.node.states,
        area = areaOf(placed.visiblePart, context.image),
        problem = context.problems[placed.path],
        properties = propertyRowsOf(placed.node, placed.visiblePart.takeIf(::hasArea), context.wording),
    )

internal fun pathText(path: List<Int>): String = path.joinToString(".")
