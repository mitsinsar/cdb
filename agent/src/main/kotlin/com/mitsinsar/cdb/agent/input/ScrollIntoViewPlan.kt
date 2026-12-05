package com.mitsinsar.cdb.agent.input

import com.mitsinsar.cdb.protocol.request.ScrollDirection
import com.mitsinsar.cdb.protocol.tree.Bounds
import com.mitsinsar.cdb.protocol.tree.UiNode
import com.mitsinsar.cdb.protocol.tree.WindowTree
import com.mitsinsar.cdb.protocol.tree.clipInside
import com.mitsinsar.cdb.protocol.tree.hasArea
import com.mitsinsar.cdb.protocol.tree.isScrollPaneRole
import com.mitsinsar.cdb.protocol.tree.shownPart

private data class ClippedStep(
    val node: UiNode,
    val clip: Bounds?,
)

internal fun nearestClippingPane(
    windowTree: WindowTree,
    node: UiNode,
): UiNode? {
    val ancestors = stepsDownTo(windowTree.root, node, clipAbove = null)?.dropLast(1) ?: return null
    return ancestors.lastOrNull { step -> isClippingPane(step, node.bounds) }?.node
}

internal fun paneViewport(
    windowTree: WindowTree,
    pane: UiNode,
): Bounds? = stepsDownTo(windowTree.root, pane, clipAbove = null)?.last()?.clip

internal fun scrollDirectionToward(
    node: Bounds,
    viewport: Bounds,
): ScrollDirection? =
    when {
        node.y < viewport.y -> ScrollDirection.UP
        node.y + node.height > viewport.y + viewport.height -> ScrollDirection.DOWN
        node.x < viewport.x -> ScrollDirection.LEFT
        node.x + node.width > viewport.x + viewport.width -> ScrollDirection.RIGHT
        else -> null
    }

internal data class NodeMovement(
    val previous: Bounds?,
    val current: Bounds,
)

internal fun shouldKeepScrolling(
    movement: NodeMovement,
    steps: Int,
    maxSteps: Int,
): Boolean = steps < maxSteps && movement.previous != movement.current

private fun isClippingPane(
    step: ClippedStep,
    nodeBounds: Bounds,
): Boolean {
    val viewport = step.clip ?: return false
    if (!isScrollPaneRole(step.node.role) || !hasArea(viewport)) return false
    return shownPart(nodeBounds, step.node.bounds) != nodeBounds
}

private fun stepsDownTo(
    node: UiNode,
    target: UiNode,
    clipAbove: Bounds?,
): List<ClippedStep>? {
    val clip = clipInside(node, clipAbove)
    val step = ClippedStep(node, clip)
    if (node === target) return listOf(step)
    val below = node.children.firstNotNullOfOrNull { child -> stepsDownTo(child, target, clip) }
    return below?.let { listOf(step) + it }
}
