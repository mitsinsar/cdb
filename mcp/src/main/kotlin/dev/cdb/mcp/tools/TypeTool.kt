package dev.cdb.mcp.tools

import dev.cdb.mcp.CdbTools

private val typeSchema =
    ToolSchema(
        ToolName.TYPE,
        listOf(
            appProperty,
            windowProperty,
            nonEmptyStringProperty(ParameterName.TEXT),
            stringProperty(ParameterName.INTO),
            stringProperty(ParameterName.INTO_TAG),
            containsProperty,
            indexProperty,
            booleanProperty(ParameterName.CLEAR),
        ),
        required = listOf(ParameterName.TEXT),
    )

internal fun typeTool(tools: CdbTools): CdbTool<TypeRequest> = CdbTool(typeSchema, ::readTypeRequest, tools::type)

private fun readTypeRequest(arguments: ToolArguments): ArgumentRead<TypeRequest> {
    val request =
        TypeRequest(
            app = arguments.app(),
            window = arguments.window(),
            text = arguments.requiredString(ParameterName.TEXT),
            into = arguments.string(ParameterName.INTO),
            intoTag = arguments.string(ParameterName.INTO_TAG),
            contains = arguments.contains(),
            index = arguments.index(),
            clear = arguments.flag(ParameterName.CLEAR),
        )
    return arguments.requestOf(request, ::typeProblem)
}

private fun typeProblem(request: TypeRequest): String? {
    if (request.text.isEmpty()) return ArgumentText.empty(ParameterName.TEXT)
    val target = InputTarget(request.into, request.intoTag, request.contains, request.index)
    return inputTargetProblem(target, INTO_NAMES)
}
