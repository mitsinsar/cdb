package dev.cdb.mcp.tools

import dev.cdb.mcp.CdbTools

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
    return arguments.requestOf(request, ::tapProblem)
}

private fun tapProblem(request: TapRequest): String? {
    val givenTargetCount = listOfNotNull(request.text, request.tag, request.at).size
    if (givenTargetCount != 1) {
        return ArgumentText.exactlyOne(listOf(ParameterName.TEXT, ParameterName.TAG, ParameterName.AT))
    }
    if (request.contains && request.text == null) return ArgumentText.containsNeedsText(ParameterName.TEXT)
    if (request.index != null && request.at != null) return ArgumentText.INDEX_WITH_AT
    return null
}
