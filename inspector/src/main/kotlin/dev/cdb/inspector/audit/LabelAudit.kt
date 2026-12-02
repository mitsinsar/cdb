package dev.cdb.inspector.audit

import dev.cdb.protocol.tree.NodeState
import dev.cdb.protocol.tree.UiNode
import dev.cdb.protocol.tree.WindowTree
import dev.cdb.protocol.tree.isActionableRole
import dev.cdb.protocol.tree.isScrollPaneRole
import dev.cdb.protocol.tree.isWindowLevelRole

fun auditLabels(window: WindowTree): List<LabelFinding> = findingsUnder(window.root, emptyList())

private fun findingsUnder(
    node: UiNode,
    path: List<Int>,
): List<LabelFinding> {
    val own = problemOf(node)?.let { problem -> LabelFinding(problem, node.copy(children = emptyList()), path) }
    val below = node.children.flatMapIndexed { index, child -> findingsUnder(child, path + index) }
    return listOfNotNull(own) + below
}

private fun problemOf(node: UiNode): LabelProblem? {
    if (NodeState.SHOWING !in node.states || !node.name.isNullOrBlank()) return null
    if (isControlRole(node.role)) return LabelProblem.UNLABELLED_CONTROL
    if (isElementWorthNaming(node)) return LabelProblem.UNNAMED_ELEMENT
    return null
}

private fun isControlRole(role: String): Boolean = isActionableRole(role) && !isScrollPaneRole(role)

private fun isElementWorthNaming(node: UiNode): Boolean =
    node.children.isEmpty() &&
        node.bounds.width > 0 &&
        node.bounds.height > 0 &&
        !isWindowLevelRole(node.role)
