package dev.cdb.agent.window

import dev.cdb.agent.edt.toOutcome
import dev.cdb.agent.server.ClientLink
import dev.cdb.agent.server.CommandHandler
import dev.cdb.protocol.request.Command
import dev.cdb.protocol.request.WindowChange
import dev.cdb.protocol.response.AgentError
import dev.cdb.protocol.response.CommandResult
import dev.cdb.protocol.response.Response.Outcome

internal const val CLOSE_NOT_SUPPORTED_MESSAGE = "This agent cannot apply the window change \"close\" yet"

internal class ChangeWindowCommand(
    private val setup: WindowCommandSetup,
    private val showing: () -> List<WindowHandle>,
) : CommandHandler {
    private val edtRunner = setup.edtRunner
    private val windowWait = WindowWait(setup.edtRunner, setup.clock)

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
            is WindowChange.Move, is WindowChange.Resize, WindowChange.Minimise, WindowChange.Restore -> {
                changeAndSettle(window, change)
            }

            WindowChange.Focus -> {
                focus(window)
            }

            is WindowChange.Close -> {
                Outcome.Failure(AgentError.BadRequest(CLOSE_NOT_SUPPORTED_MESSAGE))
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
