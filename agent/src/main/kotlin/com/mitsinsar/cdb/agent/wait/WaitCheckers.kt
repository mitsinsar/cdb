package com.mitsinsar.cdb.agent.wait

import com.mitsinsar.cdb.protocol.request.Command
import com.mitsinsar.cdb.protocol.request.WaitCondition

internal class WaitCheckers(
    private val sources: WaitSources,
) : WaitCheckerFactory {
    override fun create(command: Command.Wait): WaitChecker =
        when (command.condition) {
            WaitCondition.Idle -> {
                IdleTracker(sources.recomposerState)
            }

            is WaitCondition.Appears, is WaitCondition.Gone, is WaitCondition.Changes, is WaitCondition.Holds -> {
                TreeWaitChecker(
                    command,
                    sources,
                )
            }
        }
}
