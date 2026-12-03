package com.mitsinsar.cdb.cli.record

import com.mitsinsar.cdb.cli.screenshot.pngBytesOf
import java.awt.image.BufferedImage

internal fun solidPng(
    width: Int,
    height: Int,
    argb: Int,
): ByteArray {
    val image = BufferedImage(width, height, BufferedImage.TYPE_INT_ARGB)
    image.setRGB(0, 0, width, height, IntArray(width * height) { argb }, 0, width)
    return pngBytesOf(image)
}
