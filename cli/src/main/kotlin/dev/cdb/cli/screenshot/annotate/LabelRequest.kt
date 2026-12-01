package dev.cdb.cli.screenshot.annotate

import dev.cdb.cli.screenshot.PixelBox

internal data class LabelRequest(
    val box: PixelBox,
    val width: Int,
    val height: Int,
)
