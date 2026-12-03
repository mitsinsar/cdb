package com.mitsinsar.cdb.cli.open

import com.mitsinsar.cdb.cli.output.jsonObjectOf
import com.mitsinsar.cdb.cli.text.alignedLines
import com.mitsinsar.cdb.protocol.json.JsonArray
import com.mitsinsar.cdb.protocol.json.JsonBoolean
import com.mitsinsar.cdb.protocol.json.JsonObject
import com.mitsinsar.cdb.protocol.json.JsonString
import com.mitsinsar.cdb.protocol.request.OpenTarget
import com.mitsinsar.cdb.protocol.response.CommandResult

internal object OpenPrinter {
    fun routeLines(routes: CommandResult.Routes): List<String> {
        val routeRows = routes.routes.map { route -> listOf(OpenText.ROUTE_LABEL, route) }
        if (!routes.handlesLinks) return alignedLines(routeRows)
        return alignedLines(routeRows + listOf(listOf(OpenText.LINKS_LABEL, OpenText.LINKS_HANDLED)))
    }

    fun routesJson(routes: CommandResult.Routes): JsonObject =
        jsonObjectOf(
            "routes" to JsonArray(routes.routes.map(::JsonString)),
            "handlesLinks" to JsonBoolean(routes.handlesLinks),
            "hasHooks" to JsonBoolean(routes.hasHooks),
        )

    fun nothingRegisteredNote(
        routes: CommandResult.Routes,
        appLabel: String,
    ): String? {
        if (routes.routes.isNotEmpty() || routes.handlesLinks) return null
        return OpenText.nothingRegistered(appLabel)
    }

    fun openedText(
        target: OpenTarget,
        appLabel: String,
    ): String = OpenText.opened(targetText(target), appLabel)

    fun openedJson(target: OpenTarget): JsonObject =
        when (target) {
            is OpenTarget.Route -> routeJson(target)
            is OpenTarget.Link -> jsonObjectOf("link" to JsonString(target.link))
        }

    private fun targetText(target: OpenTarget): String =
        when (target) {
            is OpenTarget.Route -> OpenText.routeWithParameters(target.name, target.parameters)
            is OpenTarget.Link -> target.link
        }

    private fun routeJson(route: OpenTarget.Route): JsonObject =
        jsonObjectOf(
            "route" to JsonString(route.name),
            "parameters" to JsonObject(route.parameters.mapValues { (_, value) -> JsonString(value) }),
        )
}
