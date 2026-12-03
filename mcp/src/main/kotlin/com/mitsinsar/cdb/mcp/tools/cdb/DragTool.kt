package com.mitsinsar.cdb.mcp.tools.cdb

import com.mitsinsar.cdb.protocol.request.DRAG_MAX_DURATION_MS
import com.mitsinsar.cdb.protocol.request.DRAG_MAX_STEPS
import com.mitsinsar.cdb.protocol.request.DRAG_MAX_VIA_POINTS
import com.mitsinsar.cdb.protocol.request.DRAG_MIN_DURATION_MS
import com.mitsinsar.cdb.protocol.request.DRAG_MIN_STEPS

private val dragSchema =
    ToolSchema(
        ToolName.DRAG,
        pointerGestureProperties() +
            listOf(
                stringProperty(ParameterName.TO),
                booleanProperty(ParameterName.TO_CONTAINS),
                stringProperty(ParameterName.TO_TAG),
                integerProperty(ParameterName.TO_INDEX, FIRST_INDEX.toLong()),
                stringProperty(ParameterName.TO_ROLE),
                booleanProperty(ParameterName.TO_REGEX),
                pointProperty(ParameterName.TO_AT),
                markProperty(ParameterName.TO_MARK),
                pointListProperty(ParameterName.VIA, DRAG_MAX_VIA_POINTS),
                stepsProperty(ParameterName.STEPS, DRAG_MIN_STEPS..DRAG_MAX_STEPS),
                integerProperty(ParameterName.DURATION_MS, DRAG_MIN_DURATION_MS..DRAG_MAX_DURATION_MS),
            ),
    )

internal fun dragTool(tools: CdbTools): CdbTool<DragRequest> = CdbTool(dragSchema, ::readDragRequest, tools::drag)

private fun readDragRequest(arguments: ToolArguments): ArgumentRead<DragRequest> {
    val request =
        DragRequest(
            from = arguments.pointerGesture(),
            to = arguments.string(ParameterName.TO),
            toContains = arguments.flag(ParameterName.TO_CONTAINS),
            toTag = arguments.string(ParameterName.TO_TAG),
            toIndex = arguments.int(ParameterName.TO_INDEX, FIRST_INDEX),
            toRole = arguments.string(ParameterName.TO_ROLE),
            toRegex = arguments.flag(ParameterName.TO_REGEX),
            toAt = arguments.point(ParameterName.TO_AT),
            toMark = arguments.mark(ParameterName.TO_MARK),
            steps = arguments.steps(ParameterName.STEPS, DRAG_MIN_STEPS..DRAG_MAX_STEPS),
            durationMs = arguments.longWithin(ParameterName.DURATION_MS, DRAG_MIN_DURATION_MS..DRAG_MAX_DURATION_MS),
            via = arguments.points(ParameterName.VIA),
        )
    return arguments.requestOf(request)
}
