package com.mitsinsar.cdb.cli.screenshot.annotate

import com.mitsinsar.cdb.cli.screenshot.PixelBox

internal data class LabelRequest(
    val box: PixelBox,
    val width: Int,
    val height: Int,
)
