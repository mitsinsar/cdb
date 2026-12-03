package com.mitsinsar.cdb.agent.hooks

import java.net.URI
import java.util.function.Consumer
import java.util.function.Supplier

internal data class AppHooks(
    val states: List<NamedReader>,
    val routes: List<NamedHandler>,
    val linkHandler: LinkHandler,
) {
    val hasRegistrations: Boolean
        get() = states.isNotEmpty() || routes.isNotEmpty() || linkHandler is LinkHandler.Registered
}

internal data class NamedReader(
    val name: String,
    val reader: Supplier<*>,
)

internal data class NamedHandler(
    val name: String,
    val handler: Consumer<Map<String, String>>,
)

internal sealed interface LinkHandler {
    data class Registered(
        val handler: Consumer<URI>,
    ) : LinkHandler

    data object None : LinkHandler
}
