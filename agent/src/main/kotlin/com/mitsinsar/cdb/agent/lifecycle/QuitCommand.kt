package com.mitsinsar.cdb.agent.lifecycle

import com.mitsinsar.cdb.agent.edt.EdtRunner
import com.mitsinsar.cdb.agent.edt.toOutcome
import com.mitsinsar.cdb.agent.server.ClientLink
import com.mitsinsar.cdb.agent.server.CommandHandler
import com.mitsinsar.cdb.protocol.request.Command
import com.mitsinsar.cdb.protocol.response.CommandResult
import com.mitsinsar.cdb.protocol.response.Response.Outcome
import java.awt.AWTEvent
import java.awt.Window
import java.awt.event.WindowEvent

internal class QuitCommand(
    private val edtRunner: EdtRunner,
    private val closingEvents: () -> List<AWTEvent>,
    private val post: (AWTEvent) -> Unit,
) : CommandHandler {
    override fun handle(
        command: Command,
        client: ClientLink,
    ): Outcome =
        edtRunner.run { askWindowsToClose() }.toOutcome(edtRunner.timeoutMessage) { closedWindows ->
            Outcome.Success(CommandResult.QuitRequested(closedWindows))
        }

    // Posted rather than dispatched, so the answer goes back before the app starts closing, and an app that asks
    // "Save changes?" is not blocked inside this call.
    private fun askWindowsToClose(): Int {
        val events = closingEvents()
        events.forEach(post)
        return events.size
    }
}

internal fun showingWindowClosingEvents(): List<AWTEvent> =
    Window
        .getOwnerlessWindows()
        .filter { window -> window.isShowing }
        .map { window -> WindowEvent(window, WindowEvent.WINDOW_CLOSING) }
