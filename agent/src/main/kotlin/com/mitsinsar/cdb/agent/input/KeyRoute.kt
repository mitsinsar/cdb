package com.mitsinsar.cdb.agent.input

import com.mitsinsar.cdb.protocol.request.KeyPress
import com.mitsinsar.cdb.protocol.request.WindowSelector
import com.mitsinsar.cdb.protocol.response.AgentError

internal sealed interface KeyRoute {
    class ToMenuItem(
        val path: List<String>,
        val click: () -> Unit,
    ) : KeyRoute

    data class ToFocusedElement(
        val keyPress: KeyPress,
    ) : KeyRoute
}

internal sealed interface KeyRouting {
    data class Routed(
        val routes: List<KeyRoute>,
    ) : KeyRouting

    data class Refused(
        val error: AgentError,
    ) : KeyRouting
}

internal fun interface ShortcutRouter {
    fun route(
        keys: List<KeyPress>,
        window: WindowSelector?,
    ): KeyRouting
}
