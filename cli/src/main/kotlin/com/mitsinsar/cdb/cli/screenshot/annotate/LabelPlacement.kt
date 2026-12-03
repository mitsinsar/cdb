package com.mitsinsar.cdb.cli.screenshot.annotate

import com.mitsinsar.cdb.cli.screenshot.PixelBox
import kotlin.math.min

internal fun placeLabels(
    requests: List<LabelRequest>,
    imageWidth: Int,
    imageHeight: Int,
): List<PixelBox> {
    val image = ImageArea(imageWidth, imageHeight)
    return requests.fold(emptyList()) { placed, request -> placed + placementOf(request, placed, image) }
}

private data class ImageArea(
    val width: Int,
    val height: Int,
) {
    fun contains(label: PixelBox): Boolean =
        label.x >= 0 && label.y >= 0 && label.right <= width && label.bottom <= height
}

private fun placementOf(
    request: LabelRequest,
    placed: List<PixelBox>,
    image: ImageArea,
): PixelBox =
    positionsOf(request).firstOrNull { label ->
        image.contains(label) && placed.none { other -> other.overlaps(label) }
    } ?: insideTopLeftWithin(request, image)

private fun positionsOf(request: LabelRequest): List<PixelBox> {
    val box = request.box
    return listOf(
        PixelBox(box.x, box.y - request.height, request.width, request.height),
        PixelBox(box.x, box.y, request.width, request.height),
        PixelBox(box.x, box.bottom, request.width, request.height),
        PixelBox(box.right - request.width, box.y, request.width, request.height),
    )
}

private fun insideTopLeftWithin(
    request: LabelRequest,
    image: ImageArea,
): PixelBox {
    val width = min(request.width, image.width)
    val height = min(request.height, image.height)
    val x = request.box.x.coerceIn(0, image.width - width)
    val y = request.box.y.coerceIn(0, image.height - height)
    return PixelBox(x, y, width, height)
}
