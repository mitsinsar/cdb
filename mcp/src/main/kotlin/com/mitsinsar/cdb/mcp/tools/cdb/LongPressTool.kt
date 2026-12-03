package com.mitsinsar.cdb.mcp.tools.cdb

import com.mitsinsar.cdb.protocol.request.LONG_PRESS_MAX_MS
import com.mitsinsar.cdb.protocol.request.LONG_PRESS_MIN_MS

private val longPressSchema =
    ToolSchema(
        ToolName.LONG_PRESS,
        pointerGestureProperties() + integerProperty(ParameterName.HOLD_MS, LONG_PRESS_MIN_MS..LONG_PRESS_MAX_MS),
    )

internal fun longPressTool(tools: CdbTools): CdbTool<LongPressRequest> =
    CdbTool(longPressSchema, ::readLongPressRequest, tools::longPress)

private fun readLongPressRequest(arguments: ToolArguments): ArgumentRead<LongPressRequest> {
    val request =
        LongPressRequest(
            target = arguments.pointerGesture(),
            holdMs = arguments.longWithin(ParameterName.HOLD_MS, LONG_PRESS_MIN_MS..LONG_PRESS_MAX_MS),
        )
    return arguments.requestOf(request)
}
