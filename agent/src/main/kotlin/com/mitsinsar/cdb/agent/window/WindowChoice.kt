package com.mitsinsar.cdb.agent.window

import com.mitsinsar.cdb.agent.tree.isWindowSelectedBy
import com.mitsinsar.cdb.protocol.request.WindowSelector
import com.mitsinsar.cdb.protocol.response.AgentError
import com.mitsinsar.cdb.protocol.response.MissingSubject
import com.mitsinsar.cdb.protocol.window.WindowInfo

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
): Boolean {
    if (selector == null) return true
    return isWindowSelectedBy(selector, window.index, window.title)
}
