package dev.cdb.cli.screenshot.element

import dev.cdb.cli.screenshot.ScreenshotFlagNames
import dev.cdb.cli.text.roleAndName
import dev.cdb.protocol.request.MarkedElement

internal object ElementShotText {
    const val WITH_MARKS =
        "A screenshot of one element takes no ${ScreenshotFlagNames.MARKS}; " +
            "${ScreenshotFlagNames.MARKS} numbers the elements of a whole window."
    const val WITH_COMPARE =
        "A screenshot of one element takes no ${ScreenshotFlagNames.COMPARE}; compare a whole window instead."

    fun moved(element: MarkedElement): String =
        "The element ${roleAndName(element.role, element.name)} moved or changed between finding it and taking " +
            "the picture. Run the command again."

    fun notVisible(
        element: MarkedElement,
        windowHeader: String,
    ): String =
        "${roleAndName(element.role, element.name)} is not visible in $windowHeader " +
            "(scrolled out of view or covered by its container's edge)."
}
