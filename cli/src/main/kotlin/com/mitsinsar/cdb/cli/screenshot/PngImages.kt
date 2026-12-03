package com.mitsinsar.cdb.cli.screenshot

import java.awt.image.BufferedImage
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.io.IOException
import javax.imageio.ImageIO
import javax.imageio.stream.MemoryCacheImageInputStream
import javax.imageio.stream.MemoryCacheImageOutputStream

private const val PNG_FORMAT = "png"

internal class PixelImage(
    val width: Int,
    val height: Int,
    val argb: IntArray,
)

// ImageIO's default streams cache on disk and add a shutdown hook on their first use, which throws while the JVM shuts
// down. A recording finished by a shutdown hook can decode or encode its first image then, so the cache is in memory.
internal fun readPng(png: ByteArray): BufferedImage? =
    decodedOrNull { ImageIO.read(MemoryCacheImageInputStream(ByteArrayInputStream(png))) }

// ImageIO readers can throw unchecked exceptions on a truncated or crafted file, not only IOException.
internal fun decodedOrNull(decode: () -> BufferedImage?): BufferedImage? =
    try {
        decode()
    } catch (_: IOException) {
        null
    } catch (_: RuntimeException) {
        null
    }

internal fun pngBytesOf(image: BufferedImage): ByteArray {
    val output = ByteArrayOutputStream()
    MemoryCacheImageOutputStream(output).use { stream -> ImageIO.write(image, PNG_FORMAT, stream) }
    return output.toByteArray()
}

internal fun pixelImageOf(image: BufferedImage): PixelImage =
    PixelImage(image.width, image.height, image.getRGB(0, 0, image.width, image.height, null, 0, image.width))

internal fun imageOf(pixels: PixelImage): BufferedImage {
    val image = BufferedImage(pixels.width, pixels.height, BufferedImage.TYPE_INT_ARGB)
    image.setRGB(0, 0, pixels.width, pixels.height, pixels.argb, 0, pixels.width)
    return image
}
