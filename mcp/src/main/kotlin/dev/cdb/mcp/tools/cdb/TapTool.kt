package dev.cdb.mcp.tools.cdb

private val tapSchema =
    ToolSchema(
        ToolName.TAP,
        listOf(
            appProperty,
            windowProperty,
            stringProperty(ParameterName.TEXT),
            stringProperty(ParameterName.TAG),
            pointProperty(ParameterName.AT),
            containsProperty,
            indexProperty,
        ),
    )

internal fun tapTool(tools: CdbTools): CdbTool<TapRequest> = CdbTool(tapSchema, ::readTapRequest, tools::tap)

private fun readTapRequest(arguments: ToolArguments): ArgumentRead<TapRequest> {
    val request =
        TapRequest(
            app = arguments.app(),
            window = arguments.window(),
            text = arguments.string(ParameterName.TEXT),
            tag = arguments.string(ParameterName.TAG),
            at = arguments.point(ParameterName.AT),
            contains = arguments.contains(),
            index = arguments.index(),
        )
    return arguments.requestOf(request)
}
