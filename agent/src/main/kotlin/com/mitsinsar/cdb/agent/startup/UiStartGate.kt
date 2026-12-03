package com.mitsinsar.cdb.agent.startup

import com.mitsinsar.cdb.agent.server.ClientLink
import com.mitsinsar.cdb.agent.server.CommandHandler
import com.mitsinsar.cdb.agent.wait.WaitCheck
import com.mitsinsar.cdb.agent.wait.WaitChecker
import com.mitsinsar.cdb.agent.wait.WaitCheckerFactory
import com.mitsinsar.cdb.protocol.request.Command
import com.mitsinsar.cdb.protocol.response.Response.Outcome

internal class UiStartGate(
    private val uiStart: UiStart,
) {
    fun guard(
        answerBeforeStart: Outcome,
        createHandler: () -> CommandHandler,
    ): CommandHandler = GatedHandler(uiStart, answerBeforeStart, lazy(createHandler))

    fun guardChecks(createCheckers: () -> WaitCheckerFactory): WaitCheckerFactory =
        GatedCheckers(uiStart, lazy(createCheckers))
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

private class GatedCheckers(
    private val uiStart: UiStart,
    private val checkers: Lazy<WaitCheckerFactory>,
) : WaitCheckerFactory {
    override fun create(command: Command.Wait): WaitChecker =
        GatedChecker(uiStart, lazy { checkers.value.create(command) })
}

private class GatedChecker(
    private val uiStart: UiStart,
    private val checker: Lazy<WaitChecker>,
) : WaitChecker {
    override fun check(): WaitCheck {
        if (!uiStart.isStarted()) return WaitCheck.UiNotStarted
        return checker.value.check()
    }
}
