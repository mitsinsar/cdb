package com.mitsinsar.cdb.mcp.tools.cdb

private const val RESULTS_FIELD = "results"

private val killSchema =
    ToolSchema(
        ToolName.KILL,
        listOf(
            appProperty,
            booleanProperty(ParameterName.ALL),
            durationProperty(ParameterName.TIMEOUT_MS),
            booleanProperty(ParameterName.FORCE),
            booleanProperty(ParameterName.NO_FORCE),
        ),
    )

internal fun killTool(tools: CdbTools): CdbTool<KillRequest> =
    CdbTool(killSchema, ::readKillRequest) { request -> tools.kill(request).withJsonUnder(RESULTS_FIELD) }

private fun readKillRequest(arguments: ToolArguments): ArgumentRead<KillRequest> {
    val request =
        KillRequest(
            app = arguments.app(),
            all = arguments.flag(ParameterName.ALL),
            timeoutMs = arguments.duration(ParameterName.TIMEOUT_MS),
            force = arguments.flag(ParameterName.FORCE),
            noForce = arguments.flag(ParameterName.NO_FORCE),
        )
    return arguments.requestOf(request)
}
