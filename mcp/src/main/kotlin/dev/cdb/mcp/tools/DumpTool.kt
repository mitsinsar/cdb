package dev.cdb.mcp.tools

import dev.cdb.mcp.CdbTools

private const val SHALLOWEST_MAX_DEPTH = 1

private val dumpSchema =
    ToolSchema(
        ToolName.DUMP,
        listOf(
            appProperty,
            windowProperty,
            stringProperty(ParameterName.FILTER),
            integerProperty(ParameterName.MAX_DEPTH, SHALLOWEST_MAX_DEPTH.toLong()),
        ),
    )

internal fun dumpTool(tools: CdbTools): CdbTool<DumpRequest> = CdbTool(dumpSchema, ::readDumpRequest, tools::dump)

private fun readDumpRequest(arguments: ToolArguments): ArgumentRead<DumpRequest> {
    val request =
        DumpRequest(
            app = arguments.app(),
            window = arguments.window(),
            filter = arguments.string(ParameterName.FILTER),
            maxDepth = arguments.int(ParameterName.MAX_DEPTH, SHALLOWEST_MAX_DEPTH),
        )
    return arguments.requestOf(request)
}
