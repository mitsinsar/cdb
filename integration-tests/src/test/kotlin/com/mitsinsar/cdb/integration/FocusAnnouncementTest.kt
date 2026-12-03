@file:OptIn(InternalCdbApi::class)

package com.mitsinsar.cdb.integration

import com.mitsinsar.cdb.client.InternalCdbApi
import com.mitsinsar.cdb.client.connection.ClientResult
import com.mitsinsar.cdb.protocol.request.Command
import com.mitsinsar.cdb.protocol.request.WaitCondition
import com.mitsinsar.cdb.protocol.response.AgentError
import com.mitsinsar.cdb.protocol.response.CommandResult
import com.mitsinsar.cdb.protocol.response.Response
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.io.TempDir
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.MethodSource
import java.nio.file.Path

private const val FOCUSABLE_BUTTON_NAME = "Increment"
private const val DUMPS_AFTER_TAP = 15
private const val GONE_WAIT_TIMEOUT_MS = 1_000L

class FocusAnnouncementTest {
    @ParameterizedTest
    @MethodSource(SAMPLE_APPS_SOURCE)
    fun `lists the whole window in every dump right after a tap moves focus`(
        sample: SampleAppBuild,
        @TempDir cdbHome: Path,
    ) {
        val partialDumps =
            withSearchField(sample, cdbHome) { app ->
                app.client.send(tapText(FOCUSABLE_BUTTON_NAME))
                List(DUMPS_AFTER_TAP) { dumpTree(app) }.count { tree -> !isWholeWindow(tree) }
            }

        assertEquals(0, partialDumps, "Dumps that were incomplete or left out the \"$SEARCH_FIELD_NAME\" field")
    }

    @ParameterizedTest
    @MethodSource(SAMPLE_APPS_SOURCE)
    fun `does not report an element gone while a tap moves focus`(
        sample: SampleAppBuild,
        @TempDir cdbHome: Path,
    ) {
        val result =
            withSearchField(sample, cdbHome) { app ->
                app.client.send(tapText(FOCUSABLE_BUTTON_NAME))
                val condition = WaitCondition.Gone(byText(SEARCH_FIELD_NAME))
                app.client.send(waitFor(condition, WaitOptions(timeoutMs = GONE_WAIT_TIMEOUT_MS)))
            }

        assertTrue(errorOf(result) is AgentError.Timeout, "Result: $result")
    }

    private fun dumpTree(app: SampleAppProcess): CommandResult.TreeResult? {
        val outcome = (app.client.send(Command.Dump(window = null)) as? ClientResult.Answered)?.outcome
        return (outcome as? Response.Outcome.Success)?.result as? CommandResult.TreeResult
    }

    private fun isWholeWindow(tree: CommandResult.TreeResult?): Boolean {
        val names =
            tree
                ?.windows
                .orEmpty()
                .flatMap { window -> flattenNodes(window.root) }
                .map { node -> node.name }
        return tree?.isComplete == true && SEARCH_FIELD_NAME in names
    }
}
