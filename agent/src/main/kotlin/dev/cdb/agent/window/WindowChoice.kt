package dev.cdb.agent.window

import dev.cdb.protocol.request.WindowSelector
import dev.cdb.protocol.response.AgentError
import dev.cdb.protocol.response.MissingSubject
import dev.cdb.protocol.window.WindowInfo

internal sealed interface WindowChoice {
    data class Chosen(
        val window: DescribedWindow,
    ) : WindowChoice

    sealed interface Miss : WindowChoice

    data class NoMatch(
        val showingTitles: List<String>,
    ) : Miss

    data class Several(
        val windows: List<WindowInfo>,
    ) : Miss
}

internal fun chooseWindow(
    described: List<DescribedWindow>,
    selector: WindowSelector?,
): WindowChoice {
    val matches = described.filter { window -> isSelectedBy(window.info, selector) }
    return when (matches.size) {
        0 -> WindowChoice.NoMatch(described.map { window -> window.info.title })
        1 -> WindowChoice.Chosen(matches.single())
        else -> WindowChoice.Several(matches.map { window -> window.info })
    }
}

internal fun WindowChoice.Miss.toAgentError(): AgentError =
    when (this) {
        is WindowChoice.NoMatch -> AgentError.NotFound(showingTitles, MissingSubject.WINDOW)
        is WindowChoice.Several -> AgentError.Ambiguous(matches = emptyList(), windows = windows)
    }

private fun isSelectedBy(
    window: WindowInfo,
    selector: WindowSelector?,
): Boolean =
    when (selector) {
        null -> true
        is WindowSelector.ByTitle -> window.title == selector.title
        is WindowSelector.ByIndex -> window.index == selector.index
    }
