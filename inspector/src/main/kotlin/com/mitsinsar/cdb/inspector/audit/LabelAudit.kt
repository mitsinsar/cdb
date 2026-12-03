package com.mitsinsar.cdb.inspector.audit

import com.mitsinsar.cdb.protocol.tree.NodeState
import com.mitsinsar.cdb.protocol.tree.UiNode
import com.mitsinsar.cdb.protocol.tree.WindowTree
import com.mitsinsar.cdb.protocol.tree.isActionableRole
import com.mitsinsar.cdb.protocol.tree.isScrollPaneRole
import com.mitsinsar.cdb.protocol.tree.isWindowLevelRole

fun auditLabels(window: WindowTree): List<LabelFinding> = findingsUnder(window.root, emptyList())

private fun findingsUnder(
    node: UiNode,
    path: List<Int>,
): List<LabelFinding> {
    val own = findingOf(node, path)
    val below = node.children.flatMapIndexed { index, child -> findingsUnder(child, path + index) }
    return listOfNotNull(own) + below
}

private fun findingOf(
    node: UiNode,
    path: List<Int>,
): LabelFinding? {
    val problem = problemOf(node) ?: return null
    return LabelFinding(problem, node.copy(children = emptyList()), path)
}

private fun problemOf(node: UiNode): LabelProblem? {
    if (!isAudited(node) || !node.name.isNullOrBlank()) return null
    if (isControlRole(node.role)) return LabelProblem.UNLABELLED_CONTROL
    if (isElementWorthNaming(node)) return LabelProblem.UNNAMED_ELEMENT
    return null
}

// A screen reader reaches a control scrolled out of view by scrolling to it, so the audit checks it too.
private fun isAudited(node: UiNode): Boolean = NodeState.SHOWING in node.states || NodeState.SCROLLED_OUT in node.states

private fun isControlRole(role: String): Boolean = isActionableRole(role) && !isScrollPaneRole(role)

private fun isElementWorthNaming(node: UiNode): Boolean =
    node.children.isEmpty() &&
        node.bounds.width > 0 &&
        node.bounds.height > 0 &&
        !isWindowLevelRole(node.role)
