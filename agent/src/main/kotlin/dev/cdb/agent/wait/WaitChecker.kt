package dev.cdb.agent.wait

import dev.cdb.protocol.request.Command

internal fun interface WaitChecker {
    fun check(): WaitCheck
}

internal fun interface WaitCheckerFactory {
    fun create(command: Command.Wait): WaitChecker
}
