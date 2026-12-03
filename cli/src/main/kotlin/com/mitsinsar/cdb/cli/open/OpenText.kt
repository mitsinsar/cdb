package com.mitsinsar.cdb.cli.open

import com.mitsinsar.cdb.cli.closestSuffix
import com.mitsinsar.cdb.cli.text.quoted

internal object OpenText {
    const val HELP = "Open a page or a deep link the app registers with cdb-hooks."
    const val EXAMPLE = "Example: cdb open settings tab=privacy\n\nExample: cdb open myapp://item/42"
    const val TARGET_HELP =
        "A route followed by name=value parameters, or a link with a scheme. Without it, lists what can be opened."
    const val ROUTE_LABEL = "route"
    const val LINKS_LABEL = "links"
    const val LINKS_HANDLED = "handled by the app"

    fun nothingRegistered(appLabel: String): String =
        "$appLabel registers no routes and no link handler. An app adds them with cdb-hooks: see docs/hooks.md."

    fun opened(
        target: String,
        appLabel: String,
    ): String = "Opened $target in $appLabel."

    fun routeWithParameters(
        name: String,
        parameters: Map<String, String>,
    ): String {
        if (parameters.isEmpty()) return name
        val pairs = parameters.entries.joinToString(", ") { (parameter, value) -> "$parameter=$value" }
        return "$name ($pairs)"
    }

    fun noRoute(
        name: String,
        appLabel: String,
        closest: List<String>,
    ): String {
        if (closest.isEmpty()) return "No route ${quoted(name)} in $appLabel: it registers no routes with cdb-hooks."
        return "No route ${quoted(name)} in $appLabel.${closestSuffix(closest)}"
    }

    fun noLinkHandler(
        link: String,
        appLabel: String,
    ): String = "$appLabel registers no link handler, so it cannot open $link."

    fun routeHandlerThrew(
        name: String,
        appLabel: String,
        exception: String,
    ): String = "The handler of route $name in $appLabel threw $exception."

    fun linkHandlerThrew(
        link: String,
        appLabel: String,
        exception: String,
    ): String = "The link handler of $appLabel threw $exception while opening $link."
}
