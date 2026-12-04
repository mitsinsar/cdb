package com.mitsinsar.cdb.cli

import com.mitsinsar.cdb.client.connection.targetWaitOf
import com.mitsinsar.cdb.protocol.request.Command
import com.mitsinsar.cdb.protocol.request.TapTarget
import com.mitsinsar.cdb.protocol.response.AgentError
import com.mitsinsar.cdb.protocol.response.MissingSubject

internal const val NO_TARGET_WAIT_MS = 0L

private val waitableSubjects = setOf(MissingSubject.ELEMENT, MissingSubject.WINDOW)

internal fun waitedMsOf(refusal: NotFoundRefusal): Long {
    if (refusal.error.subject !in waitableSubjects) return NO_TARGET_WAIT_MS
    if (!canWaitForTargetsOf(refusal.command)) return NO_TARGET_WAIT_MS
    return targetWaitOf(refusal.command)
}

internal fun waitedMsOf(refusal: AgentRefusal): Long {
    val error = refusal.error as? AgentError.NotFound ?: return NO_TARGET_WAIT_MS
    return waitedMsOf(NotFoundRefusal(refusal.app, refusal.command, error))
}

internal fun withoutTargetWait(command: Command): Command =
    when (command) {
        is Command.Tap -> command.copy(targetWaitMs = NO_TARGET_WAIT_MS)
        is Command.DoubleTap -> command.copy(targetWaitMs = NO_TARGET_WAIT_MS)
        is Command.RightClick -> command.copy(targetWaitMs = NO_TARGET_WAIT_MS)
        is Command.Hover -> command.copy(targetWaitMs = NO_TARGET_WAIT_MS)
        is Command.LongPress -> command.copy(targetWaitMs = NO_TARGET_WAIT_MS)
        is Command.Drag -> command.copy(targetWaitMs = NO_TARGET_WAIT_MS)
        is Command.Scroll -> command.copy(targetWaitMs = NO_TARGET_WAIT_MS)
        is Command.Type -> command.copy(targetWaitMs = NO_TARGET_WAIT_MS)
        is Command.Key -> command.copy(targetWaitMs = NO_TARGET_WAIT_MS)
        is Command.Paste -> command.copy(targetWaitMs = NO_TARGET_WAIT_MS)
        else -> command
    }

// The agent answers a mark miss at once: a mark points into a past screenshot, so waiting cannot bring it back.
private fun canWaitForTargetsOf(command: Command): Boolean {
    val targets = targetsOf(command)
    return targets.isNotEmpty() && targets.none { target -> target is TapTarget.ByMark }
}
