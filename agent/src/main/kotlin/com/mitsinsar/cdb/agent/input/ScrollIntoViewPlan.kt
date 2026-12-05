package com.mitsinsar.cdb.agent.input

import com.mitsinsar.cdb.protocol.request.ScrollDirection
import com.mitsinsar.cdb.protocol.tree.Bounds
import com.mitsinsar.cdb.protocol.tree.UiNode
import com.mitsinsar.cdb.protocol.tree.WindowTree
import com.mitsinsar.cdb.protocol.tree.clipInside
import com.mitsinsar.cdb.protocol.tree.hasArea
import com.mitsinsar.cdb.protocol.tree.isSamePlace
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
): ScrollDirection? {
    if (isShown(node, viewport)) return null
    return directionOutOf(pointToReach(node, viewport), viewport)
}

private fun pointToReach(
    node: Bounds,
    viewport: Bounds,
): Bounds {
    val isLargerThanViewport = node.width > viewport.width || node.height > viewport.height
    if (!isLargerThanViewport) return node
    return Bounds(x = node.center.x, y = node.center.y, width = 0.0, height = 0.0)
}

private fun directionOutOf(
    reach: Bounds,
    viewport: Bounds,
): ScrollDirection? =
    when {
        reach.y < viewport.y -> ScrollDirection.UP
        reach.y + reach.height > viewport.y + viewport.height -> ScrollDirection.DOWN
        reach.x < viewport.x -> ScrollDirection.LEFT
        reach.x + reach.width > viewport.x + viewport.width -> ScrollDirection.RIGHT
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
): Boolean = steps < maxSteps && !hasStayedPut(movement)

private fun hasStayedPut(movement: NodeMovement): Boolean {
    val previous = movement.previous ?: return false
    return isSamePlace(previous, movement.current)
}

private fun isClippingPane(
    step: ClippedStep,
    nodeBounds: Bounds,
): Boolean {
    val viewport = step.clip ?: return false
    if (!isScrollPaneRole(step.node.role) || !hasArea(viewport)) return false
    return !isSamePlace(shownPart(nodeBounds, step.node.bounds), nodeBounds)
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
