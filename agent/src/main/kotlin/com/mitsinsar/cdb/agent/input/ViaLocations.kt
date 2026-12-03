package com.mitsinsar.cdb.agent.input

import com.mitsinsar.cdb.agent.tree.titleOf
import com.mitsinsar.cdb.protocol.tree.Point
import java.awt.Window
import java.awt.Point as AwtPoint

private const val VIA_POINT_NAME = "The via point"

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
    if (outsideIndex >=
        0
    ) {
        return ViaLocations.Outside(outsideWindowMessage(VIA_POINT_NAME, via[outsideIndex], titleOf(window)))
    }
    return ViaLocations.Located(located.filterNotNull())
}
