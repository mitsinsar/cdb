package com.mitsinsar.cdb.cli

import com.mitsinsar.cdb.cli.open.OpenText
import com.mitsinsar.cdb.protocol.discovery.PortFile
import com.mitsinsar.cdb.protocol.response.AgentError
import com.mitsinsar.cdb.protocol.response.FailedHook

internal fun describeHookFailed(
    app: PortFile,
    error: AgentError.HookFailed,
): String =
    when (val hook = error.hook) {
        is FailedHook.Route -> OpenText.routeHandlerThrew(hook.name, labelOf(app), error.exception)
        is FailedHook.Link -> OpenText.linkHandlerThrew(hook.link, labelOf(app), error.exception)
    }
