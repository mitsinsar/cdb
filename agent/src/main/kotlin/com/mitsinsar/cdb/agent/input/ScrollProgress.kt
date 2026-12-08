package com.mitsinsar.cdb.agent.input

import com.mitsinsar.cdb.agent.tree.findMatchesUnder
import com.mitsinsar.cdb.agent.tree.flatten
import com.mitsinsar.cdb.protocol.request.ScrollDirection
import com.mitsinsar.cdb.protocol.request.TapTarget
import com.mitsinsar.cdb.protocol.tree.Bounds
import com.mitsinsar.cdb.protocol.tree.UiNode

internal const val UNCHANGED_STEPS_AT_END = 2

internal data class ScrollObservation(
    val target: UiNode?,
    val viewport: Bounds,
    val contentBounds: List<Bounds>,
)

internal sealed interface ScrollDecision {
    data class Shown(
        val node: UiNode,
    ) : ScrollDecision

    data object Scroll : ScrollDecision

    data object ScrollBack : ScrollDecision

    data object EndReached : ScrollDecision
}

internal fun observeScroll(
    target: TapTarget,
    scrolled: UiNode,
): ScrollObservation {
    val viewport = scrolled.bounds
    val matches = findMatchesUnder(scrolled, target)
    val shownMatch = matches.firstOrNull { match -> isShown(match.bounds, viewport) }
    val content = scrolled.children.flatMap(::flatten)
    return ScrollObservation(shownMatch ?: matches.firstOrNull(), viewport, content.map(UiNode::bounds))
}

internal fun decideScroll(
    current: ScrollObservation,
    previous: List<ScrollObservation>,
    direction: ScrollDirection,
): ScrollDecision {
    val target = current.target
    if (target != null && isShown(target.bounds, current.viewport)) return ScrollDecision.Shown(target)
    if (target != null && hasPassed(target, current.viewport, direction)) return ScrollDecision.ScrollBack
    if (hasStoppedMoving(current, previous)) return ScrollDecision.EndReached
    return ScrollDecision.Scroll
}

private fun hasPassed(
    target: UiNode,
    viewport: Bounds,
    direction: ScrollDirection,
): Boolean = scrollDirectionToward(target.bounds, viewport) == oppositeOf(direction)

internal fun scrollDirectionAfter(
    decision: ScrollDecision,
    requested: ScrollDirection,
): ScrollDirection = if (decision == ScrollDecision.ScrollBack) oppositeOf(requested) else requested

private fun oppositeOf(direction: ScrollDirection): ScrollDirection =
    when (direction) {
        ScrollDirection.UP -> ScrollDirection.DOWN
        ScrollDirection.DOWN -> ScrollDirection.UP
        ScrollDirection.LEFT -> ScrollDirection.RIGHT
        ScrollDirection.RIGHT -> ScrollDirection.LEFT
    }

private fun hasStoppedMoving(
    current: ScrollObservation,
    previous: List<ScrollObservation>,
): Boolean {
    val lastObservations = previous.takeLast(UNCHANGED_STEPS_AT_END)
    if (lastObservations.size < UNCHANGED_STEPS_AT_END) return false
    return lastObservations.none { observation -> hasMoved(observation, current) }
}

internal fun hasMoved(
    from: ScrollObservation,
    to: ScrollObservation,
): Boolean = from.contentBounds != to.contentBounds
