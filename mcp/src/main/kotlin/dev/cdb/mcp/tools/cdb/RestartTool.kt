package dev.cdb.mcp.tools.cdb

private val restartSchema =
    ToolSchema(
        ToolName.RESTART,
        listOf(
            appProperty,
            stringMapProperty(ParameterName.ENV),
            durationProperty(ParameterName.STOP_TIMEOUT_MS),
            durationProperty(ParameterName.TIMEOUT_MS),
        ) + environmentProperties,
    )

internal fun restartTool(tools: CdbTools): CdbTool<RestartRequest> =
    CdbTool(restartSchema, ::readRestartRequest, tools::restart)

private fun readRestartRequest(arguments: ToolArguments): ArgumentRead<RestartRequest> {
    val request =
        RestartRequest(
            app = arguments.app(),
            env = arguments.stringMap(ParameterName.ENV).orEmpty(),
            stopTimeoutMs = arguments.duration(ParameterName.STOP_TIMEOUT_MS),
            timeoutMs = arguments.duration(ParameterName.TIMEOUT_MS),
            locale = arguments.string(ParameterName.LOCALE),
            timeZone = arguments.string(ParameterName.TIME_ZONE),
            scale = arguments.number(ParameterName.SCALE),
        )
    return arguments.requestOf(request)
}
