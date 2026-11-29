package dev.cdb.agent.startup

import dev.cdb.agent.server.ClientLink
import dev.cdb.agent.server.CommandHandler
import dev.cdb.protocol.request.Command
import dev.cdb.protocol.response.Response.Outcome

internal class UiStartGate(
    private val uiStart: UiStart,
) {
    fun guard(
        answerBeforeStart: Outcome,
        createHandler: () -> CommandHandler,
    ): CommandHandler = GatedHandler(uiStart, answerBeforeStart, lazy(createHandler))
}

// The handler is created only once the UI has started: loading a handler class can load AWT classes.
private class GatedHandler(
    private val uiStart: UiStart,
    private val answerBeforeStart: Outcome,
    private val handler: Lazy<CommandHandler>,
) : CommandHandler {
    override fun handle(
        command: Command,
        client: ClientLink,
    ): Outcome {
        if (!uiStart.isStarted()) return answerBeforeStart
        return handler.value.handle(command, client)
    }
}
