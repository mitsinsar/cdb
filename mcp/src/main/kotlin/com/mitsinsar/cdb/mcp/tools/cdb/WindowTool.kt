package com.mitsinsar.cdb.mcp.tools.cdb

import com.mitsinsar.cdb.protocol.json.JsonValue
import com.mitsinsar.cdb.protocol.request.WINDOW_CLOSE_MAX_TIMEOUT_MS
import com.mitsinsar.cdb.protocol.request.WINDOW_MAX_COORDINATE
import com.mitsinsar.cdb.protocol.request.WINDOW_MAX_SIZE

private const val SMALLEST_SIZE = 1L
private const val SHORTEST_CLOSE_TIMEOUT_MS = 0L

private val actionNames = WindowAction.entries.map { action -> action.wireName }
private val coordinateRange = -WINDOW_MAX_COORDINATE.toLong()..WINDOW_MAX_COORDINATE.toLong()
private val sizeRange = SMALLEST_SIZE..WINDOW_MAX_SIZE.toLong()
private val closeTimeoutRange = SHORTEST_CLOSE_TIMEOUT_MS..WINDOW_CLOSE_MAX_TIMEOUT_MS

private val windowSchema =
    ToolSchema(
        ToolName.WINDOW,
        listOf(
            appProperty,
            windowProperty,
            choiceProperty(ParameterName.ACTION, actionNames),
            integerProperty(ParameterName.X, coordinateRange),
            integerProperty(ParameterName.Y, coordinateRange),
            integerProperty(ParameterName.WIDTH, sizeRange),
            integerProperty(ParameterName.HEIGHT, sizeRange),
            integerProperty(ParameterName.TIMEOUT_MS, closeTimeoutRange),
        ),
        required = listOf(ParameterName.ACTION),
    )

internal fun windowTool(tools: CdbTools): CdbTool<WindowRequest> =
    CdbTool(windowSchema, ::readWindowRequest, tools::window)

private fun readWindowRequest(arguments: ToolArguments): ArgumentRead<WindowRequest> {
    val values =
        WindowValues(
            app = arguments.app(),
            window = arguments.window(),
            x = arguments.longWithin(ParameterName.X, coordinateRange)?.toInt(),
            y = arguments.longWithin(ParameterName.Y, coordinateRange)?.toInt(),
            width = arguments.longWithin(ParameterName.WIDTH, sizeRange)?.toInt(),
            height = arguments.longWithin(ParameterName.HEIGHT, sizeRange)?.toInt(),
            timeoutMs = arguments.longWithin(ParameterName.TIMEOUT_MS, closeTimeoutRange),
        )
    val request = arguments.requiredValue(ParameterName.ACTION, ArgumentText.oneOf(actionNames), ::asAction)
    return arguments.checked(request.flatMap { action -> windowRequestOf(action, values) })
}

private fun asAction(value: JsonValue): WindowAction? =
    WindowAction.entries.firstOrNull { action -> action.wireName == asString(value) }
