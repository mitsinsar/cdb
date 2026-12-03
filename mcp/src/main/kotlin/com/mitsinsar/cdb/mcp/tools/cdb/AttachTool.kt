package com.mitsinsar.cdb.mcp.tools.cdb

private val attachSchema =
    ToolSchema(
        ToolName.ATTACH,
        listOf(
            appProperty,
            stringProperty(ParameterName.NAME),
            durationProperty(ParameterName.TIMEOUT_MS),
        ),
        required = listOf(ParameterName.APP),
    )

internal fun attachTool(tools: CdbTools): CdbTool<AttachRequest> =
    CdbTool(attachSchema, ::readAttachRequest, tools::attach)

private fun readAttachRequest(arguments: ToolArguments): ArgumentRead<AttachRequest> {
    val request =
        arguments.requiredNonEmptyString(ParameterName.APP).map { app ->
            AttachRequest(
                app = app,
                name = arguments.string(ParameterName.NAME),
                timeoutMs = arguments.duration(ParameterName.TIMEOUT_MS),
            )
        }
    return arguments.checked(request)
}
