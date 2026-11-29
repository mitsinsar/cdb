package dev.cdb.agent.screenshot

import dev.cdb.protocol.response.CaptureMethod
import java.awt.image.BufferedImage

internal sealed interface WindowShot {
    data class Captured(
        val image: BufferedImage,
        val method: CaptureMethod,
        val scale: Double,
    ) : WindowShot

    data class OnScreen(
        val area: ScreenArea,
    ) : WindowShot

    data class NoWindowMatches(
        val showingTitles: List<String>,
    ) : WindowShot

    data object Blank : WindowShot

    data object Abandoned : WindowShot
}
