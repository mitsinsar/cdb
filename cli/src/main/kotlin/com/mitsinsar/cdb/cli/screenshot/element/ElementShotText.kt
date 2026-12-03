package com.mitsinsar.cdb.cli.screenshot.element

import com.mitsinsar.cdb.cli.screenshot.ScreenshotModeNames
import com.mitsinsar.cdb.cli.text.numberText
import com.mitsinsar.cdb.cli.text.roleAndName
import com.mitsinsar.cdb.protocol.request.MarkedElement

internal object ElementShotText {
    const val NEEDS_A_TREE = "a screenshot of one element"

    fun withMarks(names: ScreenshotModeNames): String =
        "A screenshot of one element takes no ${names.marks}; ${names.marks} numbers the elements of a whole window."

    fun withCompare(names: ScreenshotModeNames): String =
        "A screenshot of one element takes no ${names.compare}; compare a whole window instead."

    fun captured(cropped: CroppedElement): String {
        val crop = cropped.picture.crop
        return "Captured ${roleAndName(cropped.element)}: ${crop.width}x${crop.height} pixels " +
            "at scale ${numberText(cropped.result.scale)}."
    }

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
