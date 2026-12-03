package com.mitsinsar.cdb.agent.window

import com.mitsinsar.cdb.agent.edt.toOutcome
import com.mitsinsar.cdb.agent.server.ClientLink
import com.mitsinsar.cdb.agent.server.CommandHandler
import com.mitsinsar.cdb.protocol.request.Command
import com.mitsinsar.cdb.protocol.request.WindowChange
import com.mitsinsar.cdb.protocol.response.CommandResult
import com.mitsinsar.cdb.protocol.response.Response.Outcome

internal class ChangeWindowCommand(
    private val setup: WindowCommandSetup,
    private val showing: () -> List<WindowHandle>,
) : CommandHandler {
    private val edtRunner = setup.edtRunner
    private val windowWait = WindowWait(setup.edtRunner, setup.clock)
    private val minimisedChange = MinimisedChange(setup, windowWait)

    override fun handle(
        command: Command,
        client: ClientLink,
    ): Outcome {
        val request = command as Command.ChangeWindow
        return edtRunner.run { chooseTarget(request) }.toOutcome(edtRunner.timeoutMessage) { target ->
            when (target) {
                is ChangeTarget.Ready -> applyChange(target.window, request.change)
                is ChangeTarget.Answered -> target.outcome
            }
        }
    }

    private fun chooseTarget(request: Command.ChangeWindow): ChangeTarget =
        when (val choice = chooseWindow(describeWindows(showing()), request.window)) {
            is WindowChoice.Chosen -> targetOf(choice.window, request.change)
            is WindowChoice.Miss -> ChangeTarget.Answered(Outcome.Failure(choice.toAgentError()))
        }

    private fun applyChange(
        window: DescribedWindow,
        change: WindowChange,
    ): Outcome =
        when (change) {
            is WindowChange.Move, is WindowChange.Resize -> {
                changeAndSettle(window, change)
            }

            WindowChange.Minimise, WindowChange.Restore -> {
                minimisedChange.applyAndDescribe(window.handle, change) { describeAfter(window) }
            }

            WindowChange.Focus -> {
                focus(window)
            }

            is WindowChange.Close -> {
                close(window, change)
            }
        }

    private fun changeAndSettle(
        window: DescribedWindow,
        change: WindowChange,
    ): Outcome =
        setup.settle
            .awaitAfter { edtRunner.run { applyEffect(window.handle, change) } }
            .toOutcome(edtRunner.timeoutMessage) { describeAfter(window) }

    private fun focus(window: DescribedWindow): Outcome =
        edtRunner.run { applyEffect(window.handle, WindowChange.Focus) }.toOutcome(edtRunner.timeoutMessage) {
            awaitFocus(window)
        }

    private fun awaitFocus(window: DescribedWindow): Outcome =
        windowWait
            .awaitUntil(WINDOW_FOCUS_WAIT_MS) { window.handle.isFocused }
            .toOutcome(edtRunner.timeoutMessage) { describeAfter(window) }

    private fun close(
        window: DescribedWindow,
        close: WindowChange.Close,
    ): Outcome =
        edtRunner.run { applyEffect(window.handle, close) }.toOutcome(edtRunner.timeoutMessage) {
            awaitClosed(window, close.timeoutMs)
        }

    private fun awaitClosed(
        window: DescribedWindow,
        timeoutMs: Long,
    ): Outcome =
        windowWait
            .awaitUntil(timeoutMs) { !window.handle.isShowing }
            .toOutcome(edtRunner.timeoutMessage) { isClosed ->
                Outcome.Success(CommandResult.WindowClosed(window.info, isClosed))
            }

    private fun describeAfter(window: DescribedWindow): Outcome =
        edtRunner
            .run { describeWindow(window.handle, window.info.index, showing()) }
            .toOutcome(edtRunner.timeoutMessage) { info -> Outcome.Success(CommandResult.WindowChanged(info)) }
}

private sealed interface ChangeTarget {
    data class Ready(
        val window: DescribedWindow,
    ) : ChangeTarget

    data class Answered(
        val outcome: Outcome,
    ) : ChangeTarget
}

private fun targetOf(
    window: DescribedWindow,
    change: WindowChange,
): ChangeTarget {
    val refusal = refusalFor(change, window.handle) ?: return ChangeTarget.Ready(window)
    return ChangeTarget.Answered(Outcome.Success(CommandResult.WindowRefused(window.info, refusal)))
}
