package dev.cdb.agent.input

import dev.cdb.agent.tree.findMatches
import dev.cdb.agent.tree.flatten
import dev.cdb.protocol.request.TapTarget
import dev.cdb.protocol.tree.Bounds
import dev.cdb.protocol.tree.Point
import dev.cdb.protocol.tree.UiNode
import dev.cdb.protocol.tree.WindowTree

private const val UNCHANGED_STEPS_AT_END = 2

// AWT reports an element's location and size as whole points, each rounded on its own, so an edge can be one point
// past the container that holds it.
private const val ROUNDING_POINTS = 1.0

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

    data object EndReached : ScrollDecision
}

internal data class ScrollHistory(
    val steps: Int = 0,
    val observations: List<ScrollObservation> = emptyList(),
    val seenTexts: Set<String> = emptySet(),
) {
    fun seeing(sight: ScrollSight.Seen): ScrollHistory =
        copy(
            observations = (observations + sight.observation).takeLast(UNCHANGED_STEPS_AT_END),
            seenTexts = seenTexts + sight.candidateTexts,
        )

    fun afterStep(): ScrollHistory = copy(steps = steps + 1)
}

internal fun observeScroll(
    windows: List<WindowTree>,
    target: TapTarget,
    scrolled: UiNode,
): ScrollObservation {
    val viewport = scrolled.bounds
    val matches = findMatches(windows, target)
    val shownMatch = matches.firstOrNull { match -> isShown(match, viewport) }
    val content = scrolled.children.flatMap(::flatten)
    return ScrollObservation(shownMatch ?: matches.firstOrNull(), viewport, content.map(UiNode::bounds))
}

internal fun decideScroll(
    current: ScrollObservation,
    previous: List<ScrollObservation>,
): ScrollDecision {
    val target = current.target
    if (target != null && isShown(target, current.viewport)) return ScrollDecision.Shown(target)
    if (hasStoppedMoving(current, previous)) return ScrollDecision.EndReached
    return ScrollDecision.Scroll
}

internal fun isShown(
    node: UiNode,
    viewport: Bounds,
): Boolean {
    val bounds = node.bounds
    val isLargerThanViewport = bounds.width > viewport.width || bounds.height > viewport.height
    if (isLargerThanViewport) return contains(viewport, bounds.center)
    return contains(viewport, bounds)
}

private fun hasStoppedMoving(
    current: ScrollObservation,
    previous: List<ScrollObservation>,
): Boolean {
    val lastObservations = previous.takeLast(UNCHANGED_STEPS_AT_END)
    if (lastObservations.size < UNCHANGED_STEPS_AT_END) return false
    return lastObservations.all { observation -> observation.contentBounds == current.contentBounds }
}

private fun contains(
    outer: Bounds,
    point: Point,
): Boolean = point.x in outer.x..right(outer) && point.y in outer.y..bottom(outer)

private fun contains(
    outer: Bounds,
    inner: Bounds,
): Boolean {
    val isAfterStart = inner.x >= outer.x - ROUNDING_POINTS && inner.y >= outer.y - ROUNDING_POINTS
    val isBeforeEnd = right(inner) <= right(outer) + ROUNDING_POINTS && bottom(inner) <= bottom(outer) + ROUNDING_POINTS
    return isAfterStart && isBeforeEnd
}

private fun right(bounds: Bounds): Double = bounds.x + bounds.width

private fun bottom(bounds: Bounds): Double = bounds.y + bounds.height
