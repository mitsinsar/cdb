package dev.cdb.inspector.view

import dev.cdb.protocol.response.CommandResult
import dev.cdb.protocol.tree.Bounds
import dev.cdb.protocol.tree.WindowTree
import kotlin.math.pow
import kotlin.math.roundToLong

internal const val AREA_DECIMALS = 2
private const val PERCENT = 100.0
private val roundingFactor = 10.0.pow(AREA_DECIMALS)

internal data class Area(
    val left: Double,
    val top: Double,
    val width: Double,
    val height: Double,
)

internal data class ImageSize(
    val width: Int,
    val height: Int,
    val scale: Double,
)

internal fun imageSizeOf(screenshot: CommandResult.ScreenshotResult): ImageSize =
    ImageSize(screenshot.width, screenshot.height, screenshot.scale)

internal fun visibleAreasOf(
    tree: WindowTree,
    image: ImageSize,
): Map<List<Int>, Area> =
    placedNodesOf(tree)
        .mapNotNull { placed -> areaOf(placed.visiblePart, image)?.let { area -> placed.path to area } }
        .toMap()

internal fun areaOf(
    visiblePart: Bounds,
    image: ImageSize,
): Area? {
    if (!hasArea(visiblePart) || image.width <= 0 || image.height <= 0) return null
    return Area(
        left = percentOf(visiblePart.x * image.scale, image.width),
        top = percentOf(visiblePart.y * image.scale, image.height),
        width = percentOf(visiblePart.width * image.scale, image.width),
        height = percentOf(visiblePart.height * image.scale, image.height),
    )
}

internal fun hasArea(bounds: Bounds): Boolean = bounds.width > 0 && bounds.height > 0

private fun percentOf(
    pixels: Double,
    imageSide: Int,
): Double = (pixels / imageSide * PERCENT * roundingFactor).roundToLong() / roundingFactor
