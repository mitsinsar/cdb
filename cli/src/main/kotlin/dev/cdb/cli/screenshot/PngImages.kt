package dev.cdb.cli.screenshot

import java.awt.image.BufferedImage
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.io.IOException
import javax.imageio.ImageIO
import javax.imageio.stream.MemoryCacheImageInputStream

private const val PNG_FORMAT = "png"

internal class PixelImage(
    val width: Int,
    val height: Int,
    val argb: IntArray,
)

// ImageIO's default stream caches on disk and adds a shutdown hook on its first use, which throws while the JVM shuts
// down. A recording finished by a shutdown hook can decode its first frame then, so the cache is kept in memory.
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
    ImageIO.write(image, PNG_FORMAT, output)
    return output.toByteArray()
}

internal fun pixelImageOf(image: BufferedImage): PixelImage =
    PixelImage(image.width, image.height, image.getRGB(0, 0, image.width, image.height, null, 0, image.width))

internal fun imageOf(pixels: PixelImage): BufferedImage {
    val image = BufferedImage(pixels.width, pixels.height, BufferedImage.TYPE_INT_ARGB)
    image.setRGB(0, 0, pixels.width, pixels.height, pixels.argb, 0, pixels.width)
    return image
}
