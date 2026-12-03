package dev.cdb.cli

import dev.cdb.cli.open.OpenText
import dev.cdb.protocol.discovery.PortFile
import dev.cdb.protocol.response.AgentError
import dev.cdb.protocol.response.FailedHook

internal fun describeHookFailed(
    app: PortFile,
    error: AgentError.HookFailed,
): String =
    when (val hook = error.hook) {
        is FailedHook.Route -> OpenText.routeHandlerThrew(hook.name, labelOf(app), error.exception)
        is FailedHook.Link -> OpenText.linkHandlerThrew(hook.link, labelOf(app), error.exception)
    }
