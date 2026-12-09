package com.mitsinsar.cdb.cli.record

import java.nio.file.Path
import javax.imageio.ImageIO
import javax.imageio.ImageReader

internal fun <T> readGif(
    path: Path,
    read: (ImageReader) -> T,
): T {
    val reader = ImageIO.getImageReadersByFormatName("gif").next()
    return ImageIO.createImageInputStream(path.toFile()).use { input ->
        reader.input = input
        try {
            read(reader)
        } finally {
            reader.dispose()
        }
    }
}

internal fun gifFrameCountOf(path: Path): Int = readGif(path) { reader -> reader.getNumImages(true) }
