package dev.cdb.mcp.tools.cdb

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
            roleProperty,
            regexProperty,
            markProperty(ParameterName.INTO_MARK),
            booleanProperty(ParameterName.CLEAR),
        ),
        required = listOf(ParameterName.TEXT),
    )

internal fun typeTool(tools: CdbTools): CdbTool<TypeRequest> = CdbTool(typeSchema, ::readTypeRequest, tools::type)

private fun readTypeRequest(arguments: ToolArguments): ArgumentRead<TypeRequest> {
    val request =
        arguments.requiredNonEmptyString(ParameterName.TEXT).map { text ->
            TypeRequest(
                app = arguments.app(),
                window = arguments.window(),
                text = text,
                into = arguments.string(ParameterName.INTO),
                intoTag = arguments.string(ParameterName.INTO_TAG),
                contains = arguments.contains(),
                index = arguments.index(),
                role = arguments.role(),
                regex = arguments.regex(),
                intoMark = arguments.mark(ParameterName.INTO_MARK),
                clear = arguments.flag(ParameterName.CLEAR),
            )
        }
    return arguments.checked(request)
}
