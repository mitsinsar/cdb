package com.mitsinsar.cdb.mcp.tools.cdb

internal fun pointerGestureProperties(): List<SchemaProperty> =
    listOf(
        appProperty,
        windowProperty,
        stringProperty(ParameterName.TEXT),
        stringProperty(ParameterName.TAG),
        pointProperty(ParameterName.AT),
        containsProperty,
        indexProperty,
        roleProperty,
        regexProperty,
        markProperty(ParameterName.MARK),
        targetWaitProperty,
        noScrollProperty,
    )

internal fun pointerGestureSchema(tool: String): ToolSchema = ToolSchema(tool, pointerGestureProperties())

internal fun doubleTapTool(tools: CdbTools): CdbTool<PointerGestureRequest> =
    pointerGestureTool(ToolName.DOUBLE_TAP, tools::doubleTap)

internal fun rightClickTool(tools: CdbTools): CdbTool<PointerGestureRequest> =
    pointerGestureTool(ToolName.RIGHT_CLICK, tools::rightClick)

internal fun hoverTool(tools: CdbTools): CdbTool<PointerGestureRequest> =
    pointerGestureTool(ToolName.HOVER, tools::hover)

private fun pointerGestureTool(
    tool: String,
    call: (PointerGestureRequest) -> ToolAnswer,
): CdbTool<PointerGestureRequest> =
    CdbTool(pointerGestureSchema(tool), { arguments -> arguments.requestOf(arguments.pointerGesture()) }, call)

internal fun ToolArguments.pointerGesture(): PointerGestureRequest =
    PointerGestureRequest(
        app = app(),
        window = window(),
        text = string(ParameterName.TEXT),
        tag = string(ParameterName.TAG),
        at = point(ParameterName.AT),
        contains = contains(),
        index = index(),
        role = role(),
        regex = regex(),
        mark = mark(ParameterName.MARK),
        waitMs = targetWait(),
        noScroll = noScroll(),
    )
