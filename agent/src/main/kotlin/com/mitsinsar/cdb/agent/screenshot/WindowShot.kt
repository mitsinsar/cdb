package com.mitsinsar.cdb.agent.screenshot

import com.mitsinsar.cdb.protocol.response.CaptureMethod
import java.awt.image.BufferedImage

internal sealed interface WindowShot {
    data class Captured(
        val image: BufferedImage,
        val method: CaptureMethod,
        val scale: Double,
        val tree: CapturedTree? = null,
    ) : WindowShot

    data class OnScreen(
        val area: ScreenArea,
        val tree: CapturedTree? = null,
    ) : WindowShot

    data class NoWindowMatches(
        val showingTitles: List<String>,
    ) : WindowShot

    data class Blank(
        val canWindowDrawItself: Boolean,
    ) : WindowShot

    data object ScreenCaptureTimedOut : WindowShot

    data object Abandoned : WindowShot
}

internal val WindowShot.capturedTree: CapturedTree?
    get() =
        when (this) {
            is WindowShot.Captured -> tree

            is WindowShot.OnScreen -> tree

            is WindowShot.NoWindowMatches,
            is WindowShot.Blank,
            WindowShot.ScreenCaptureTimedOut,
            WindowShot.Abandoned,
            -> null
        }

internal fun WindowShot.withTree(tree: CapturedTree?): WindowShot =
    when (this) {
        is WindowShot.Captured -> copy(tree = tree)

        is WindowShot.OnScreen -> copy(tree = tree)

        is WindowShot.NoWindowMatches,
        is WindowShot.Blank,
        WindowShot.ScreenCaptureTimedOut,
        WindowShot.Abandoned,
        -> this
    }
