package com.mitsinsar.cdb.agent.menu

import com.mitsinsar.cdb.agent.window.DescribedWindow
import com.mitsinsar.cdb.agent.window.WindowChoice
import com.mitsinsar.cdb.agent.window.chooseWindow
import com.mitsinsar.cdb.agent.window.toAgentError
import com.mitsinsar.cdb.protocol.request.WindowSelector
import com.mitsinsar.cdb.protocol.response.AgentError
import com.mitsinsar.cdb.protocol.response.MissingSubject
import javax.swing.JMenuBar

internal sealed interface MenuWindowChoice {
    data class Chosen(
        val window: DescribedWindow,
        val menuBar: JMenuBar,
    ) : MenuWindowChoice

    data class Miss(
        val error: AgentError,
    ) : MenuWindowChoice
}

private val noMenuBar = MenuWindowChoice.Miss(AgentError.NotFound(emptyList(), MissingSubject.MENU))

internal fun chooseMenuWindow(
    described: List<DescribedWindow>,
    selector: WindowSelector?,
): MenuWindowChoice {
    if (selector == null) return chooseOnlyMenuWindow(described)
    return when (val choice = chooseWindow(described, selector)) {
        is WindowChoice.Chosen -> chosenIfMenuBar(choice.window) ?: noMenuBar
        is WindowChoice.Miss -> MenuWindowChoice.Miss(choice.toAgentError())
    }
}

private fun chooseOnlyMenuWindow(described: List<DescribedWindow>): MenuWindowChoice {
    val withMenuBars = described.mapNotNull(::chosenIfMenuBar)
    return when (withMenuBars.size) {
        0 -> noMenuBar
        1 -> withMenuBars.single()
        else -> severalMenuWindows(withMenuBars)
    }
}

private fun severalMenuWindows(chosen: List<MenuWindowChoice.Chosen>): MenuWindowChoice =
    MenuWindowChoice.Miss(
        AgentError.Ambiguous(
            matches = emptyList(),
            windows =
                chosen.map { choice ->
                    choice.window.info
                },
        ),
    )

private fun chosenIfMenuBar(window: DescribedWindow): MenuWindowChoice.Chosen? {
    val menuBar = window.handle.menuBar ?: return null
    return MenuWindowChoice.Chosen(window, menuBar)
}
