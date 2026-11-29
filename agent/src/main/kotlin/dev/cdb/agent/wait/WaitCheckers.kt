package dev.cdb.agent.wait

import dev.cdb.protocol.request.Command
import dev.cdb.protocol.request.WaitCondition

internal class WaitCheckers(
    private val windowReader: WaitWindowReader,
    private val recomposerState: RecomposerState,
) : WaitCheckerFactory {
    override fun create(command: Command.Wait): WaitChecker =
        when (command.condition) {
            WaitCondition.Idle -> IdleTracker(recomposerState)
            else -> TreeWaitChecker(command, windowReader, recomposerState)
        }
}
