package com.mitsinsar.cdb.cli.screenshot.element

import com.mitsinsar.cdb.cli.screenshot.PixelBox
import com.mitsinsar.cdb.cli.screenshot.pixelBoxOf
import com.mitsinsar.cdb.protocol.tree.Bounds
import java.awt.image.BufferedImage

internal fun cropBoxOf(
    visiblePart: Bounds,
    scale: Double,
    imageSize: PixelSize,
): PixelBox? = pixelBoxOf(visiblePart, scale).clippedTo(imageSize.width, imageSize.height)

internal fun croppedImage(
    image: BufferedImage,
    box: PixelBox,
): BufferedImage = image.getSubimage(box.x, box.y, box.width, box.height)
