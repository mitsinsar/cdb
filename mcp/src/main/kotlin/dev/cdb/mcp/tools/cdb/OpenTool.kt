package dev.cdb.mcp.tools.cdb

private val openSchema =
    ToolSchema(
        ToolName.OPEN,
        listOf(
            appProperty,
            stringProperty(ParameterName.ROUTE),
            stringMapProperty(ParameterName.PARAMETERS),
            stringProperty(ParameterName.LINK),
        ),
    )

internal fun openTool(tools: CdbTools): CdbTool<OpenRequest> = CdbTool(openSchema, ::readOpenRequest, tools::open)

private fun readOpenRequest(arguments: ToolArguments): ArgumentRead<OpenRequest> {
    val route = arguments.string(ParameterName.ROUTE)
    val parameters = arguments.stringMap(ParameterName.PARAMETERS)
    val link = arguments.string(ParameterName.LINK)
    val request = OpenRequest(arguments.app(), route, parameters.orEmpty(), link)
    return arguments.checked(combinationChecked(request, parameters))
}

private fun combinationChecked(
    request: OpenRequest,
    givenParameters: Map<String, String>?,
): ArgumentRead<OpenRequest> {
    if (request.route != null && request.link != null) {
        return ArgumentRead.Invalid(CombinationText.eitherNotBoth(ParameterName.ROUTE, ParameterName.LINK))
    }
    if (givenParameters != null && request.route == null) {
        return ArgumentRead.Invalid(CombinationText.onlyWithParameter(ParameterName.PARAMETERS, ParameterName.ROUTE))
    }
    return ArgumentRead.Read(request)
}
