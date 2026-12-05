package com.mitsinsar.cdb.agent.check

import com.mitsinsar.cdb.agent.edt.EdtRunner
import com.mitsinsar.cdb.agent.input.PARTIAL_TREE_MESSAGE
import com.mitsinsar.cdb.agent.input.paneReadWithSavesAt
import com.mitsinsar.cdb.agent.input.saveRowAt
import com.mitsinsar.cdb.agent.server.ClientLink
import com.mitsinsar.cdb.agent.tree.EdtTreeReader
import com.mitsinsar.cdb.agent.tree.FOCUS_ANNOUNCEMENT_MESSAGE
import com.mitsinsar.cdb.agent.tree.FocusAnnouncementRetry
import com.mitsinsar.cdb.agent.tree.MASKED_VALUE
import com.mitsinsar.cdb.agent.tree.TreeReader
import com.mitsinsar.cdb.agent.tree.WindowRead
import com.mitsinsar.cdb.agent.tree.namedNode
import com.mitsinsar.cdb.agent.tree.windowOf
import com.mitsinsar.cdb.protocol.request.Command
import com.mitsinsar.cdb.protocol.request.TapTarget
import com.mitsinsar.cdb.protocol.request.TextMatch
import com.mitsinsar.cdb.protocol.request.WindowSelector
import com.mitsinsar.cdb.protocol.response.AgentError
import com.mitsinsar.cdb.protocol.response.CommandResult
import com.mitsinsar.cdb.protocol.response.MissingSubject
import com.mitsinsar.cdb.protocol.response.NotFoundReason
import com.mitsinsar.cdb.protocol.response.Response.Outcome
import com.mitsinsar.cdb.protocol.tree.NodeState
import com.mitsinsar.cdb.protocol.tree.UiNode
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

private const val TIMEOUT_MS = 1_000L
private const val PASSWORD_ROLE = "password text"
private const val SCROLLED_OUT_Y = 300.0
private const val FURTHER_SCROLLED_OUT_Y = 400.0

class FindCommandTest {
    private var nowNanos = 0L
    private val first = namedNode("Row 1")
    private val second = namedNode("Row 2")
    private val other = namedNode("Settings")
    private var windowRead: WindowRead = readOf(first, second, other)
    private val command =
        FindCommand(
            EdtTreeReader(
                EdtRunner(TIMEOUT_MS, System::nanoTime),
                TreeReader { _, _ -> windowRead },
                FocusAnnouncementRetry({ nowNanos }, { nanos -> nowNanos += nanos }),
            ),
        )

    @Test
    fun `finds every match in tree order without answering ambiguous`() {
        val outcome = find(regex("^Row"))

        assertEquals(matches(first, second), outcome)
    }

    @Test
    fun `lists a toggle and its label when both match`() {
        val toggle =
            namedNode("Remember me", role = "check box").let { node ->
                node.copy(
                    states =
                        node.states + NodeState.CHECKED,
                )
            }
        val label = namedNode("Remember me", role = "label")
        windowRead = readOf(toggle, label)

        val outcome = find(regex("^Remember me\$"))

        assertEquals(matches(toggle, label), outcome)
    }

    @Test
    fun `answers the closest names when nothing matches`() {
        val outcome = find(regex("^Setings\$"))

        assertEquals(Outcome.Failure(AgentError.NotFound(listOf("Settings", "Row 1", "Row 2"))), outcome)
    }

    @Test
    fun `picks the match at the index`() {
        val outcome = find(TapTarget.ByText("Row", TextMatch.CONTAINS, index = 1))

        assertEquals(matches(second), outcome)
    }

    @Test
    fun `answers a bad request when the index is past the matches`() {
        val outcome = find(TapTarget.ByText("Row", TextMatch.CONTAINS, index = 2))

        assertEquals(Outcome.Failure(AgentError.BadRequest("Index 2 is out of range; 2 elements match")), outcome)
    }

    @Test
    fun `answers the matches without their children`() {
        windowRead = readOf(namedNode("Group", children = listOf(first)))

        val outcome = find(TapTarget.ByText("Group", TextMatch.EXACT, index = null))

        assertEquals(matches(namedNode("Group")), outcome)
    }

    @Test
    fun `masks the value of a password field`() {
        windowRead = readOf(namedNode("Password", role = PASSWORD_ROLE).copy(value = "hunter2"))

        val outcome = find(TapTarget.ByText("Password", TextMatch.EXACT, index = null))

        assertEquals(MASKED_VALUE, valuesOf(outcome).single())
    }

    @Test
    fun `answers the showing window titles when no window matches`() {
        windowRead = WindowRead.NoWindowMatches(listOf("Main", "Settings"))

        val outcome = command.handle(Command.Find(regex("."), WindowSelector.ByTitle("Mian")), ClientLink { false })

        val missing = AgentError.NotFound(listOf("Main", "Settings"), MissingSubject.WINDOW)
        assertEquals(Outcome.Failure(missing), outcome)
    }

    @Test
    fun `answers a timeout when no element matches on a partial tree`() {
        windowRead = readOf(first, isComplete = false)

        val outcome = find(TapTarget.ByText("Settings", TextMatch.EXACT, index = null))

        assertEquals(Outcome.Failure(AgentError.Timeout(PARTIAL_TREE_MESSAGE)), outcome)
    }

    @Test
    fun `answers a timeout while the focus is being announced`() {
        windowRead = readOf(first, isFocusBeingAnnounced = true)

        val outcome = find(TapTarget.ByText("Settings", TextMatch.EXACT, index = null))

        assertEquals(Outcome.Failure(AgentError.Timeout(FOCUS_ANNOUNCEMENT_MESSAGE)), outcome)
    }

    @Test
    fun `answers only scrolled out for find`() {
        windowRead = paneReadWithSavesAt(SCROLLED_OUT_Y, FURTHER_SCROLLED_OUT_Y)

        val outcome = find(TapTarget.ByText("Save", TextMatch.EXACT, index = null))

        val expected = AgentError.NotFound(listOf("Pane"), reason = NotFoundReason.ONLY_SCROLLED_OUT, count = 2)
        assertEquals(Outcome.Failure(expected), outcome)
    }

    @Test
    fun `answers a plain miss when the scrolled out match is in no scroll pane`() {
        windowRead = readOf(saveRowAt(SCROLLED_OUT_Y))

        val outcome = find(TapTarget.ByText("Save", TextMatch.EXACT, index = null))

        assertEquals(Outcome.Failure(AgentError.NotFound(emptyList())), outcome)
    }

    private fun find(target: TapTarget): Outcome =
        command.handle(Command.Find(target, window = null), ClientLink { false })

    @Test
    fun `marks a miss inside a file dialog`() {
        windowRead = WindowRead.Windows(listOf(windowOf().copy(isFileDialog = true)), false, true, false)

        val outcome = find(regex("^Save$"))

        val expected = AgentError.NotFound(emptyList(), reason = NotFoundReason.IN_FILE_DIALOG)
        assertEquals(Outcome.Failure(expected), outcome)
    }

    @Test
    fun `marks a miss when no window is named and a file dialog is among the windows`() {
        val fileDialog = windowOf().copy(index = 1, isFileDialog = true)
        windowRead = WindowRead.Windows(listOf(windowOf(other), fileDialog), false, true, false)

        val outcome = find(regex("^Open$"))

        val expected = AgentError.NotFound(listOf("Settings"), reason = NotFoundReason.IN_FILE_DIALOG)
        assertEquals(Outcome.Failure(expected), outcome)
    }

    private fun regex(pattern: String) = TapTarget.ByText(pattern, TextMatch.REGEX, index = null)

    private fun matches(vararg nodes: UiNode): Outcome = Outcome.Success(CommandResult.Matches(nodes.toList()))

    private fun valuesOf(outcome: Outcome): List<String?> =
        ((outcome as Outcome.Success).result as CommandResult.Matches).nodes.map { node -> node.value }

    private fun readOf(
        vararg nodes: UiNode,
        isComplete: Boolean = true,
        isFocusBeingAnnounced: Boolean = false,
    ): WindowRead = WindowRead.Windows(listOf(windowOf(*nodes)), hasTestTags = false, isComplete, isFocusBeingAnnounced)
}
