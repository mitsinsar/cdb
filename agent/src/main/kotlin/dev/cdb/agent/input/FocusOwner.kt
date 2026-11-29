package dev.cdb.agent.input

import dev.cdb.agent.edt.EdtOutcome
import dev.cdb.agent.edt.EdtRun
import dev.cdb.agent.edt.EdtRunner
import dev.cdb.agent.internalErrorOf
import dev.cdb.agent.tree.FOCUS_ANNOUNCEMENT_MESSAGE
import dev.cdb.agent.tree.TreeReader
import dev.cdb.agent.tree.WindowRead
import dev.cdb.agent.tree.allNodes
import dev.cdb.agent.tree.closestWindowTitles
import dev.cdb.agent.tree.findShowingWindow
import dev.cdb.protocol.request.Command
import dev.cdb.protocol.request.TapTarget
import dev.cdb.protocol.request.WindowSelector
import dev.cdb.protocol.response.AgentError
import dev.cdb.protocol.response.MissingSubject
import dev.cdb.protocol.tree.NodeState
import dev.cdb.protocol.tree.UiNode
import dev.cdb.protocol.tree.WindowTree
import java.awt.Component

internal data class FocusRequest(
    val target: TapTarget?,
    val window: WindowSelector?,
    val noFocusMessage: String,
)

internal sealed interface FocusLookup {
    data class Found(
        val component: Component,
        val node: UiNode?,
    ) : FocusLookup

    data class Refused(
        val error: AgentError,
    ) : FocusLookup
}

internal fun interface FocusFinder {
    fun find(request: FocusRequest): FocusLookup
}

// Keys go to the component that holds keyboard focus when its window is active: the window's most recent focus
// owner. The app is usually not the active application while cdb drives it, so AWT's own focus owner is null.
// Whether an element has focus is Compose's own focus, which shows as the focused state in the tree.
internal class FocusOwner(
    private val edtRunner: EdtRunner,
    private val treeReader: TreeReader,
    private val settledClick: SettledClick,
) : FocusFinder {
    override fun find(request: FocusRequest): FocusLookup {
        val target = request.target ?: return onEdt { run -> findFocusedElement(request, run) }
        return when (val click = settledClick.click(Command.Tap(target, request.window))) {
            is TargetClick.Clicked -> onEdt { run -> receiverAfterClick(click, run) }
            is TargetClick.Refused -> FocusLookup.Refused(click.error)
            TargetClick.Abandoned -> timedOut()
            TargetClick.FocusBeingAnnounced -> FocusLookup.Refused(AgentError.Timeout(FOCUS_ANNOUNCEMENT_MESSAGE))
        }
    }

    private fun findFocusedElement(
        request: FocusRequest,
        run: EdtRun,
    ): FocusLookup =
        when (val windowRead = treeReader.readWindows(request.window, run.deadlineNanos)) {
            is WindowRead.NoWindowMatches -> {
                windowMissing(
                    closestWindowTitles(windowRead.showingTitles, request.window),
                )
            }

            is WindowRead.Windows -> {
                receiverInFocusedWindow(windowRead, request.noFocusMessage)
            }
        }

    private fun receiverInFocusedWindow(
        windowRead: WindowRead.Windows,
        noFocusMessage: String,
    ): FocusLookup {
        val focusedWindow =
            windowRead.windows.firstOrNull(::hasFocusedElement) ?: return noFocusedElement(windowRead, noFocusMessage)
        val receiver =
            findShowingWindow(focusedWindow.index)?.mostRecentFocusOwner
                ?: return FocusLookup.Refused(AgentError.BadRequest(noFocusMessage))
        return FocusLookup.Found(receiver, node = null)
    }

    private fun noFocusedElement(
        windowRead: WindowRead.Windows,
        noFocusMessage: String,
    ): FocusLookup {
        if (!windowRead.isComplete) return FocusLookup.Refused(AgentError.Timeout(PARTIAL_TREE_MESSAGE))
        return FocusLookup.Refused(AgentError.BadRequest(noFocusMessage))
    }

    // Runs once the click has been dispatched and Compose has recomposed, so the focus it moved shows in the tree.
    private fun receiverAfterClick(
        click: TargetClick.Clicked,
        run: EdtRun,
    ): FocusLookup {
        val node = click.node ?: return receiverIn(click)
        val windowRead = treeReader.readWindows(WindowSelector.ByIndex(node.windowIndex), run.deadlineNanos)
        return when (windowRead) {
            is WindowRead.NoWindowMatches -> windowMissing(emptyList())
            is WindowRead.Windows -> receiverIfFocused(windowRead, click, node)
        }
    }

    private fun receiverIfFocused(
        windowRead: WindowRead.Windows,
        click: TargetClick.Clicked,
        node: UiNode,
    ): FocusLookup {
        if (isFocused(windowRead.windows, node)) return receiverIn(click)
        if (!windowRead.isComplete) return FocusLookup.Refused(AgentError.Timeout(PARTIAL_TREE_MESSAGE))
        return FocusLookup.Refused(
            AgentError.BadRequest("The ${node.role} \"${describe(node)}\" did not take keyboard focus"),
        )
    }

    private fun receiverIn(click: TargetClick.Clicked): FocusLookup {
        val receiver =
            click.window.mostRecentFocusOwner
                ?: return FocusLookup.Refused(AgentError.BadRequest("The window has no component that takes keys"))
        return FocusLookup.Found(receiver, click.node)
    }

    private fun onEdt(block: (EdtRun) -> FocusLookup): FocusLookup =
        when (val outcome = edtRunner.run(block)) {
            is EdtOutcome.Done -> outcome.value
            EdtOutcome.TimedOut -> timedOut()
            is EdtOutcome.Failed -> FocusLookup.Refused(internalErrorOf(outcome.error))
        }

    private fun timedOut(): FocusLookup = FocusLookup.Refused(AgentError.Timeout(edtRunner.timeoutMessage))

    private fun windowMissing(closestTitles: List<String>): FocusLookup =
        FocusLookup.Refused(AgentError.NotFound(closestTitles, MissingSubject.WINDOW))
}

private fun hasFocusedElement(windowTree: WindowTree): Boolean =
    allNodes(listOf(windowTree)).any { node -> NodeState.FOCUSED in node.states }

private fun isFocused(
    windows: List<WindowTree>,
    target: UiNode,
): Boolean =
    allNodes(windows).any { node ->
        NodeState.FOCUSED in node.states && node.role == target.role && node.bounds == target.bounds
    }

private fun describe(node: UiNode): String = node.name ?: node.testTag.orEmpty()
