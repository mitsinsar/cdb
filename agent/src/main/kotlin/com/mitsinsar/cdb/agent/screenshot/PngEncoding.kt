package com.mitsinsar.cdb.agent.screenshot

import java.awt.image.BufferedImage
import java.io.ByteArrayOutputStream
import javax.imageio.ImageIO

private const val PNG_FORMAT = "png"

internal fun encodePng(image: BufferedImage): ByteArray {
    val output = ByteArrayOutputStream()
    check(ImageIO.write(image, PNG_FORMAT, output)) { "No PNG writer for a ${image.width}x${image.height} image" }
    return output.toByteArray()
}
