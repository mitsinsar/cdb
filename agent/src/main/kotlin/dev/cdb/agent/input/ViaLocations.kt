package dev.cdb.agent.input

import dev.cdb.agent.tree.titleOf
import dev.cdb.protocol.tree.Point
import java.awt.Window
import java.awt.Point as AwtPoint

internal sealed interface ViaLocations {
    data class Located(
        val points: List<AwtPoint>,
    ) : ViaLocations

    data class Outside(
        val message: String,
    ) : ViaLocations
}

internal fun PointerEvents.locateVia(
    pressed: PointerTarget,
    window: Window,
    via: List<Point>,
): ViaLocations {
    val located = via.map { point -> locateFor(pressed, window, point) }
    val outsideIndex = located.indexOf(null)
    if (outsideIndex >= 0) return ViaLocations.Outside(viaOutsideMessage(via[outsideIndex], window))
    return ViaLocations.Located(located.filterNotNull())
}

private fun viaOutsideMessage(
    point: Point,
    window: Window,
): String {
    val pointText = "${coordinateText(point.x)},${coordinateText(point.y)}"
    return "The via point $pointText is outside the window \"${titleOf(window)}\""
}

private fun coordinateText(coordinate: Double): String {
    val whole = coordinate.toLong()
    return if (whole.toDouble() == coordinate) whole.toString() else coordinate.toString()
}
