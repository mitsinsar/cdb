package com.mitsinsar.cdb.mcp.tools.cdb

import com.mitsinsar.cdb.protocol.json.JsonValue
import java.net.URI
import java.net.URISyntaxException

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
    val route = arguments.nonEmptyString(ParameterName.ROUTE)
    val parameters = arguments.read(ParameterName.PARAMETERS, ArgumentText.AN_OBJECT_OF_NAMED_STRINGS, ::asNamedStrings)
    val link = arguments.read(ParameterName.LINK, ArgumentText.A_LINK_WITH_A_SCHEME, ::asLinkWithScheme)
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

private fun asNamedStrings(value: JsonValue): Map<String, String>? =
    asStringMap(value)?.takeIf { parameters -> parameters.keys.none(String::isEmpty) }

private fun asLinkWithScheme(value: JsonValue): String? {
    val link = asString(value) ?: return null
    val uri =
        try {
            URI(link)
        } catch (ignoredInvalid: URISyntaxException) {
            return null
        }
    return link.takeIf { uri.scheme != null }
}
