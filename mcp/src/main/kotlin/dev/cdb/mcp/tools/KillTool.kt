package dev.cdb.mcp.tools

import dev.cdb.mcp.CdbTools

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

internal fun killTool(tools: CdbTools): CdbTool<KillRequest> = CdbTool(killSchema, ::readKillRequest, tools::kill)

private fun readKillRequest(arguments: ToolArguments): ArgumentRead<KillRequest> {
    val request =
        KillRequest(
            app = arguments.app(),
            all = arguments.flag(ParameterName.ALL),
            timeoutMs = arguments.duration(ParameterName.TIMEOUT_MS),
            force = arguments.flag(ParameterName.FORCE),
            noForce = arguments.flag(ParameterName.NO_FORCE),
        )
    return arguments.requestOf(request, ::killProblem)
}

private fun killProblem(request: KillRequest): String? {
    if (request.force && request.noForce) {
        return ArgumentText.atMostOne(listOf(ParameterName.FORCE, ParameterName.NO_FORCE))
    }
    if (request.force && request.timeoutMs != null) return ArgumentText.FORCE_WITH_TIMEOUT
    if (request.all && request.app != null) return ArgumentText.ALL_WITH_APP
    return null
}
