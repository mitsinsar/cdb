package dev.cdb.cli

import dev.cdb.cli.open.OpenText
import dev.cdb.cli.state.StateText
import dev.cdb.protocol.request.Command
import dev.cdb.protocol.request.OpenTarget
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

internal fun describeMissingRoute(refusal: NotFoundRefusal): String {
    val appLabel = labelOf(refusal.app)
    val route = openTargetOf(refusal.command) as? OpenTarget.Route
    if (route == null) return MissText.noElementMatches(appLabel, refusal.error.closest)
    return OpenText.noRoute(route.name, appLabel, refusal.error.closest)
}

internal fun describeMissingLinkHandler(refusal: NotFoundRefusal): String {
    val appLabel = labelOf(refusal.app)
    val link = openTargetOf(refusal.command) as? OpenTarget.Link
    if (link == null) return MissText.noElementMatches(appLabel, refusal.error.closest)
    return OpenText.noLinkHandler(link.link, appLabel)
}

private fun openTargetOf(command: Command): OpenTarget? = (command as? Command.Open)?.target
