package com.mitsinsar.cdb.agent.check

import com.mitsinsar.cdb.agent.edt.EdtRunner
import com.mitsinsar.cdb.agent.input.PARTIAL_TREE_MESSAGE
import com.mitsinsar.cdb.agent.server.ClientLink
import com.mitsinsar.cdb.agent.tree.EdtTreeReader
import com.mitsinsar.cdb.agent.tree.FOCUS_ANNOUNCEMENT_MESSAGE
import com.mitsinsar.cdb.agent.tree.FocusAnnouncementRetry
import com.mitsinsar.cdb.agent.tree.TreeReader
import com.mitsinsar.cdb.agent.tree.WindowRead
import com.mitsinsar.cdb.agent.tree.namedNode
import com.mitsinsar.cdb.agent.tree.windowOf
import com.mitsinsar.cdb.protocol.request.Command
import com.mitsinsar.cdb.protocol.request.ElementCheck
import com.mitsinsar.cdb.protocol.request.TapTarget
import com.mitsinsar.cdb.protocol.request.TextMatch
import com.mitsinsar.cdb.protocol.request.WindowSelector
import com.mitsinsar.cdb.protocol.response.AgentError
import com.mitsinsar.cdb.protocol.response.CommandResult
import com.mitsinsar.cdb.protocol.response.MissingSubject
import com.mitsinsar.cdb.protocol.response.Response.Outcome
import com.mitsinsar.cdb.protocol.tree.UiNode
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

private const val TIMEOUT_MS = 1_000L

class AssertCommandTest {
    private var nowNanos = 0L
    private val save = namedNode("Save")
    private var windowRead: WindowRead = readOf(save)
    private val command =
        AssertCommand(
            EdtTreeReader(
                EdtRunner(TIMEOUT_MS, System::nanoTime),
                TreeReader { _, _ -> windowRead },
                FocusAnnouncementRetry({ nowNanos }, { nanos -> nowNanos += nanos }),
            ),
        )

    @Test
    fun `answers the element when the check passes`() {
        val outcome = assert(ElementCheck.Exists, named("Save"))

        assertEquals(Outcome.Success(CommandResult.Asserted(save)), outcome)
    }

    @Test
    fun `answers asserted without an element when gone passes`() {
        val outcome = assert(ElementCheck.Gone, named("Cancel"))

        assertEquals(Outcome.Success(CommandResult.Asserted(null)), outcome)
    }

    @Test
    fun `answers check failed with the element when the check does not hold`() {
        val check = ElementCheck.Gone

        val outcome = assert(check, named("Save"))

        assertEquals(Outcome.Failure(AgentError.CheckFailed(check, save)), outcome)
    }

    @Test
    fun `answers the closest names when no element matches`() {
        val outcome = assert(ElementCheck.Exists, named("Sav"))

        assertEquals(Outcome.Failure(AgentError.NotFound(listOf("Save"))), outcome)
    }

    @Test
    fun `answers ambiguous when two elements match a value check`() {
        windowRead = readOf(save, save)

        val outcome = assert(ElementCheck.HasValue("x", TextMatch.EXACT), named("Save"))

        assertEquals(Outcome.Failure(AgentError.Ambiguous(listOf(save, save))), outcome)
    }

    @Test
    fun `answers a timeout for gone on a partial tree`() {
        windowRead = readOf(save, isComplete = false)

        val outcome = assert(ElementCheck.Gone, named("Cancel"))

        assertEquals(Outcome.Failure(AgentError.Timeout(PARTIAL_TREE_MESSAGE)), outcome)
    }

    @Test
    fun `answers a timeout when no element matches on a partial tree`() {
        windowRead = readOf(save, isComplete = false)

        val outcome = assert(ElementCheck.Exists, named("Cancel"))

        assertEquals(Outcome.Failure(AgentError.Timeout(PARTIAL_TREE_MESSAGE)), outcome)
    }

    @Test
    fun `answers a timeout while the focus is being announced`() {
        windowRead = readOf(save, isFocusBeingAnnounced = true)

        val outcome = assert(ElementCheck.Exists, named("Cancel"))

        assertEquals(Outcome.Failure(AgentError.Timeout(FOCUS_ANNOUNCEMENT_MESSAGE)), outcome)
    }

    @Test
    fun `answers the showing window titles when no window matches`() {
        windowRead = WindowRead.NoWindowMatches(listOf("Main"))

        val outcome =
            command.handle(
                Command.Assert(named("Save"), ElementCheck.Exists, WindowSelector.ByTitle("Man")),
                link,
            )

        val missing = AgentError.NotFound(listOf("Main"), MissingSubject.WINDOW)
        assertEquals(Outcome.Failure(missing), outcome)
    }

    private val link = ClientLink { false }

    private fun named(name: String) = TapTarget.ByText(name, TextMatch.EXACT, index = null)

    private fun assert(
        check: ElementCheck,
        target: TapTarget,
    ): Outcome = command.handle(Command.Assert(target, check, window = null), link)

    private fun readOf(
        vararg nodes: UiNode,
        isComplete: Boolean = true,
        isFocusBeingAnnounced: Boolean = false,
    ): WindowRead = WindowRead.Windows(listOf(windowOf(*nodes)), hasTestTags = false, isComplete, isFocusBeingAnnounced)
}
