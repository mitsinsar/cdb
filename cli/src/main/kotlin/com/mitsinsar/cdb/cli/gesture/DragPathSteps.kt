package com.mitsinsar.cdb.cli.gesture

import com.mitsinsar.cdb.cli.DragText
import com.mitsinsar.cdb.protocol.request.DRAG_MAX_VIA_POINTS

internal data class DragPathCount(
    val steps: Int,
    val viaCount: Int,
)

internal data class DragPathNames(
    val steps: String,
    val via: String,
)

internal val DRAG_PATH_FLAGS = DragPathNames(DRAG_STEPS_FLAG, VIA_FLAG)

internal fun dragPathProblem(
    count: DragPathCount,
    names: DragPathNames,
): String? {
    if (count.viaCount > DRAG_MAX_VIA_POINTS) {
        return DragText.tooManyViaPoints(names.via, count.viaCount, DRAG_MAX_VIA_POINTS)
    }
    val segments = count.viaCount + 1
    if (count.steps >= segments) return null
    return DragText.tooFewSteps(names.steps, count.steps, segments)
}
