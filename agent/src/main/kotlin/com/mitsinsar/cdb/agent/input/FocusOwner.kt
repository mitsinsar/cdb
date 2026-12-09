package com.mitsinsar.cdb.agent.input

import com.mitsinsar.cdb.agent.agentErrorOf
import com.mitsinsar.cdb.agent.edt.EdtOutcome
import com.mitsinsar.cdb.agent.edt.EdtRun
import com.mitsinsar.cdb.agent.edt.EdtRunner
import com.mitsinsar.cdb.agent.server.ClientLink
import com.mitsinsar.cdb.agent.tree.FOCUS_ANNOUNCEMENT_MESSAGE
import com.mitsinsar.cdb.agent.tree.TreeReader
import com.mitsinsar.cdb.agent.tree.WindowRead
import com.mitsinsar.cdb.agent.tree.allNodes
import com.mitsinsar.cdb.agent.tree.closestWindowTitles
import com.mitsinsar.cdb.agent.tree.elementNotFound
import com.mitsinsar.cdb.agent.tree.findShowingWindow
import com.mitsinsar.cdb.protocol.request.TapTarget
import com.mitsinsar.cdb.protocol.request.WindowSelector
import com.mitsinsar.cdb.protocol.response.AgentError
import com.mitsinsar.cdb.protocol.response.MissingSubject
import com.mitsinsar.cdb.protocol.tree.NodeState
import com.mitsinsar.cdb.protocol.tree.UiNode
import com.mitsinsar.cdb.protocol.tree.WindowTree
import java.awt.Component

internal data class FocusRequest(
    val target: TapTarget?,
    val window: WindowSelector?,
    val noFocusMessage: String,
    val targetWait: TargetWaitRequest,
    val scrollIntoView: Boolean,
)

internal sealed interface FocusLookup {
    data class Found(
        val component: Component,
        val node: UiNode?,
        val scrolledSteps: Int = 0,
    ) : FocusLookup

    data class Refused(
        val error: AgentError,
    ) : FocusLookup
}

private const val FOCUS_SETTLE_MS = 1_000L

internal data class FocusSources(
    val edtRunner: EdtRunner,
    val treeReader: TreeReader,
    val targetWait: TargetWait,
)

internal fun interface FocusFinder {
    fun find(request: FocusRequest): FocusLookup
}

// Keys go to the component that holds keyboard focus when its window is active: the window's most recent focus
// owner. The app is usually not the active application while cdb drives it, so AWT's own focus owner is null.
// Whether an element has focus is Compose's own focus, which shows as the focused state in the tree.
internal class FocusOwner(
    private val sources: FocusSources,
    private val settledClick: SettledClick,
) : FocusFinder {
    private val edtRunner = sources.edtRunner
    private val treeReader = sources.treeReader

    override fun find(request: FocusRequest): FocusLookup {
        val target = request.target ?: return findFocusedElementOnceShown(request)
        val click = PointerRequest(target, request.window, TAP_GESTURE, request.targetWait, request.scrollIntoView)
        return when (val clicked = settledClick.click(click)) {
            is TargetPoint.Pointed -> receiverOnceFocused(clicked, request)
            is TargetPoint.Refused -> FocusLookup.Refused(clicked.error)
            TargetPoint.Abandoned -> timedOut()
            TargetPoint.FocusBeingAnnounced -> FocusLookup.Refused(AgentError.Timeout(FOCUS_ANNOUNCEMENT_MESSAGE))
        }
    }

    // Compose can show the focus a click moved in its tree a moment after the click was handled (seen on Compose 1.5
    // right after a tap, and on Compose 1.12 on a slow Mac), so a lookup reads again for a short while before saying
    // nothing has focus or the clicked element did not take it.
    private fun findFocusedElementOnceShown(request: FocusRequest): FocusLookup {
        val noFocus = FocusLookup.Refused(AgentError.BadRequest(request.noFocusMessage))
        return sources.targetWait.readUntilFocusShows(request.targetWait.client, noFocus) {
            onEdt { run -> findFocusedElement(request, run) }
        }
    }

    private fun receiverOnceFocused(
        click: TargetPoint.Pointed,
        request: FocusRequest,
    ): FocusLookup {
        val notFocused = click.node?.let { node -> FocusLookup.Refused(notFocusedError(node)) }
        return sources.targetWait.readUntilFocusShows(request.targetWait.client, notFocused) {
            onEdt { run -> receiverAfterClick(click, run) }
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
        if (windowRead.windows.any(WindowTree::isFileDialog)) {
            return FocusLookup.Refused(elementNotFound(emptyList(), windowRead.windows))
        }
        return FocusLookup.Refused(AgentError.BadRequest(noFocusMessage))
    }

    // Runs once the click has been dispatched and Compose has recomposed, so the focus it moved shows in the tree.
    private fun receiverAfterClick(
        click: TargetPoint.Pointed,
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
        click: TargetPoint.Pointed,
        node: UiNode,
    ): FocusLookup {
        if (isFocusedElement(windowRead.windows, node)) return receiverIn(click)
        if (hasTakenSwingFocus(click.pointer.component, click.window.mostRecentFocusOwner)) return receiverIn(click)
        if (!windowRead.isComplete) return FocusLookup.Refused(AgentError.Timeout(PARTIAL_TREE_MESSAGE))
        return FocusLookup.Refused(notFocusedError(node))
    }

    private fun onEdt(block: (EdtRun) -> FocusLookup): FocusLookup =
        when (val outcome = edtRunner.run(block)) {
            is EdtOutcome.Done -> outcome.value
            EdtOutcome.TimedOut -> timedOut()
            is EdtOutcome.Failed -> FocusLookup.Refused(agentErrorOf(outcome.error))
        }

    private fun timedOut(): FocusLookup = FocusLookup.Refused(AgentError.Timeout(edtRunner.timeoutMessage))
}

private fun TargetWait.readUntilFocusShows(
    client: ClientLink,
    focusNotShown: FocusLookup?,
    read: () -> FocusLookup,
): FocusLookup =
    readUntilFound(
        TargetWaitRequest(FOCUS_SETTLE_MS, client),
        read = read,
        isWaitableMiss = { lookup -> lookup == focusNotShown },
    )

private fun receiverIn(click: TargetPoint.Pointed): FocusLookup {
    val receiver =
        click.window.mostRecentFocusOwner
            ?: return FocusLookup.Refused(AgentError.BadRequest("The window has no component that takes keys"))
    return FocusLookup.Found(receiver, click.node, click.scrolledSteps)
}

private fun windowMissing(closestTitles: List<String>): FocusLookup =
    FocusLookup.Refused(AgentError.NotFound(closestTitles, MissingSubject.WINDOW))

private fun hasFocusedElement(windowTree: WindowTree): Boolean =
    allNodes(listOf(windowTree)).any { node -> NodeState.FOCUSED in node.states }

private fun notFocusedError(node: UiNode): AgentError =
    AgentError.BadRequest("The ${node.role} \"${describe(node)}\" did not take keyboard focus")

private fun describe(node: UiNode): String = node.name ?: node.testTag.orEmpty()
