package dev.cdb.mcp.tools

import dev.cdb.mcp.CdbTools
import dev.cdb.mcp.KeySpecResult

private val keySchema =
    ToolSchema(
        ToolName.KEY,
        listOf(
            appProperty,
            windowProperty,
            nonEmptyStringArrayProperty(ParameterName.KEYS),
            stringProperty(ParameterName.ON),
            stringProperty(ParameterName.ON_TAG),
            containsProperty,
            indexProperty,
        ),
        required = listOf(ParameterName.KEYS),
    )

internal fun keyTool(tools: CdbTools): CdbTool<KeyRequest> =
    CdbTool(keySchema, { arguments -> readKeyRequest(arguments, tools::parseKeySpec) }, tools::key)

private fun readKeyRequest(
    arguments: ToolArguments,
    parseKeySpec: (String) -> KeySpecResult,
): ArgumentRead<KeyRequest> {
    val request =
        KeyRequest(
            app = arguments.app(),
            window = arguments.window(),
            keys = readKeys(arguments, parseKeySpec),
            on = arguments.string(ParameterName.ON),
            onTag = arguments.string(ParameterName.ON_TAG),
            contains = arguments.contains(),
            index = arguments.index(),
        )
    return arguments.requestOf(request, ::keyProblem)
}

private fun readKeys(
    arguments: ToolArguments,
    parseKeySpec: (String) -> KeySpecResult,
): List<RequestedKey> {
    val specs = arguments.requiredStringList(ParameterName.KEYS)
    return specs.mapIndexedNotNull { position, spec ->
        when (val parsed = parseKeySpec(spec)) {
            is KeySpecResult.Parsed -> {
                RequestedKey(spec, parsed.keyPress)
            }

            is KeySpecResult.Invalid -> {
                arguments.reject(ArgumentText.invalidKey(position, parsed.reason))
                null
            }
        }
    }
}

private fun keyProblem(request: KeyRequest): String? {
    if (request.keys.isEmpty()) return ArgumentText.NO_KEYS
    val target = InputTarget(request.on, request.onTag, request.contains, request.index)
    return inputTargetProblem(target, ON_NAMES)
}
