package com.mitsinsar.cdb.mcp.tools.cdb

private val tapSchema = pointerGestureSchema(ToolName.TAP)

internal fun tapTool(tools: CdbTools): CdbTool<TapRequest> = CdbTool(tapSchema, ::readTapRequest, tools::tap)

private fun readTapRequest(arguments: ToolArguments): ArgumentRead<TapRequest> {
    val gesture = arguments.pointerGesture()
    val request =
        TapRequest(
            app = gesture.app,
            window = gesture.window,
            text = gesture.text,
            tag = gesture.tag,
            at = gesture.at,
            contains = gesture.contains,
            index = gesture.index,
            role = gesture.role,
            regex = gesture.regex,
            mark = gesture.mark,
            waitMs = gesture.waitMs,
            noScroll = gesture.noScroll,
        )
    return arguments.requestOf(request)
}
