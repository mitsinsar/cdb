package dev.cdb.cli

import dev.cdb.cli.state.StateText
import dev.cdb.protocol.request.Command
import dev.cdb.protocol.request.StateSelection

internal fun describeMissingState(refusal: NotFoundRefusal): String {
    val appLabel = labelOf(refusal.app)
    val name = requestedStateName(refusal.command) ?: return MissText.noElementMatches(appLabel, refusal.error.closest)
    return StateText.noStateNamed(name, appLabel, refusal.error.closest)
}

private fun requestedStateName(command: Command): String? {
    val selection = (command as? Command.ReadState)?.selection
    return (selection as? StateSelection.Named)?.name
}
