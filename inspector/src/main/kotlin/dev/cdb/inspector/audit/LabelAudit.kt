package dev.cdb.inspector.audit

import dev.cdb.protocol.tree.Bounds
import dev.cdb.protocol.tree.NodeState
import dev.cdb.protocol.tree.UiNode
import dev.cdb.protocol.tree.WindowTree
import dev.cdb.protocol.tree.clipInside
import dev.cdb.protocol.tree.isActionableRole
import dev.cdb.protocol.tree.isScrollPaneRole
import dev.cdb.protocol.tree.isScrolledOut
import dev.cdb.protocol.tree.isWindowLevelRole

fun auditLabels(window: WindowTree): List<LabelFinding> = findingsUnder(window.root, AuditPlace(emptyList(), null))

private data class AuditPlace(
    val path: List<Int>,
    val clip: Bounds?,
)

private fun findingsUnder(
    node: UiNode,
    place: AuditPlace,
): List<LabelFinding> {
    val own = findingOf(node, place)
    val childClip = clipInside(node, place.clip)
    val below =
        node.children.flatMapIndexed { index, child -> findingsUnder(child, AuditPlace(place.path + index, childClip)) }
    return listOfNotNull(own) + below
}

private fun findingOf(
    node: UiNode,
    place: AuditPlace,
): LabelFinding? {
    val problem = problemOf(node, place.clip) ?: return null
    return LabelFinding(problem, node.copy(children = emptyList()), place.path)
}

private fun problemOf(
    node: UiNode,
    clip: Bounds?,
): LabelProblem? {
    if (!isAudited(node, clip) || !node.name.isNullOrBlank()) return null
    if (isControlRole(node.role)) return LabelProblem.UNLABELLED_CONTROL
    if (isElementWorthNaming(node)) return LabelProblem.UNNAMED_ELEMENT
    return null
}

// A screen reader reaches a control scrolled out of view by scrolling to it, so the audit checks it too.
private fun isAudited(
    node: UiNode,
    clip: Bounds?,
): Boolean = NodeState.SHOWING in node.states || isScrolledOut(node.bounds, clip)

private fun isControlRole(role: String): Boolean = isActionableRole(role) && !isScrollPaneRole(role)

private fun isElementWorthNaming(node: UiNode): Boolean =
    node.children.isEmpty() &&
        node.bounds.width > 0 &&
        node.bounds.height > 0 &&
        !isWindowLevelRole(node.role)
