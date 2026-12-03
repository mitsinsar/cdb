@file:OptIn(InternalCdbApi::class)

package com.mitsinsar.cdb.integration

import com.mitsinsar.cdb.client.InternalCdbApi
import com.mitsinsar.cdb.client.connection.ClientResult
import com.mitsinsar.cdb.protocol.request.Command
import com.mitsinsar.cdb.protocol.request.FEATURE_SELECTOR_REGEX
import com.mitsinsar.cdb.protocol.request.FEATURE_SELECTOR_ROLE
import com.mitsinsar.cdb.protocol.request.KeyName
import com.mitsinsar.cdb.protocol.request.TapTarget
import com.mitsinsar.cdb.protocol.request.TextMatch
import com.mitsinsar.cdb.protocol.response.AgentError
import com.mitsinsar.cdb.protocol.response.CommandResult
import com.mitsinsar.cdb.protocol.response.Response
import com.mitsinsar.cdb.protocol.tree.NodeState
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.io.TempDir
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.MethodSource
import java.nio.file.Path

private const val CHECK_BOX_ROLE = "check box"
private const val INCREMENT_PATTERN = "^Incre"
private const val PATHOLOGICAL_PATTERN = "(a+)+$"
private val PATHOLOGICAL_NAME = "a".repeat(PATHOLOGICAL_RUN) + "!"
private const val PATHOLOGICAL_RUN = 40
private const val COUNT_AFTER_TAP = "Count: 1"
private const val COUNT_BEFORE_TAP = "Count: 0"

class SelectorTest {
    @ParameterizedTest
    @MethodSource(SAMPLE_APPS_SOURCE)
    fun `taps the element chosen by role`(
        sample: SampleAppBuild,
        @TempDir cdbHome: Path,
    ) {
        val isChecked =
            SampleAppProcess.start(sample, cdbHome).use { app ->
                awaitNamedNode(app, REMEMBER_TEXT)
                assertTapped(app.client.send(Command.Tap(TapTarget.ByRole(CHECK_BOX_ROLE, index = null), null)))
                awaitCondition(DROPPED_TIMEOUT_MS) { isRememberChecked(app) }
            }

        assertTrue(isChecked, "The check box never became CHECKED")
    }

    @ParameterizedTest
    @MethodSource(SAMPLE_APPS_SOURCE)
    fun `taps the element chosen by regex`(
        sample: SampleAppBuild,
        @TempDir cdbHome: Path,
    ) {
        val hasCounted =
            SampleAppProcess.start(sample, cdbHome).use { app ->
                awaitNamedNode(app, COUNT_BEFORE_TAP)
                assertTapped(app.client.send(Command.Tap(regexTarget(INCREMENT_PATTERN), null)))
                hasNodeNamedWithin(app, COUNT_AFTER_TAP, COUNTER_TIMEOUT_MS)
            }

        assertTrue(hasCounted, "No \"$COUNT_AFTER_TAP\" within $COUNTER_TIMEOUT_MS ms of tapping $INCREMENT_PATTERN")
    }

    @ParameterizedTest
    @MethodSource(SAMPLE_APPS_SOURCE)
    fun `lists the selector features in info`(
        sample: SampleAppBuild,
        @TempDir cdbHome: Path,
    ) {
        val result = SampleAppProcess.start(sample, cdbHome).use { app -> app.client.send(Command.Info) }

        val features = ((successOf(result) as? CommandResult.InfoResult)?.features).orEmpty()
        assertTrue(
            features.containsAll(listOf(FEATURE_SELECTOR_ROLE, FEATURE_SELECTOR_REGEX)),
            "Features in info: $features",
        )
    }

    @ParameterizedTest
    @MethodSource(SAMPLE_APPS_SOURCE)
    fun `stays responsive after a pathological regex`(
        sample: SampleAppBuild,
        @TempDir cdbHome: Path,
    ) {
        val (tapResult, dumpResult) =
            withSearchField(sample, cdbHome) { app ->
                searchFor(app, PATHOLOGICAL_NAME)
                val tap = app.client.send(Command.Tap(regexTarget(PATHOLOGICAL_PATTERN), null))
                tap to app.client.send(Command.Dump(window = null))
            }

        val failure = ((tapResult as? ClientResult.Answered)?.outcome as? Response.Outcome.Failure)?.error
        assertTrue(failure is AgentError.NotFound, "Tap answered $tapResult")
        assertTrue(successOf(dumpResult) is CommandResult.TreeResult, "Dump answered $dumpResult")
    }

    private fun searchFor(
        app: SampleAppProcess,
        query: String,
    ) {
        app.client.send(typeInto(query, byText(SEARCH_FIELD_NAME)))
        awaitFieldValue(app, SEARCH_FIELD_NAME, query)
        app.client.send(pressKeys(byText(SEARCH_FIELD_NAME), KeyName.ENTER))
        awaitNamedNode(app, "Searched: $query")
    }

    private fun regexTarget(pattern: String): TapTarget = TapTarget.ByText(pattern, TextMatch.REGEX, index = null)

    private fun isRememberChecked(app: SampleAppProcess): Boolean =
        dumpNodes(app).any { node -> node.testTag == REMEMBER_TAG && node.states.contains(NodeState.CHECKED) }

    private fun successOf(result: ClientResult): CommandResult? =
        ((result as? ClientResult.Answered)?.outcome as? Response.Outcome.Success)?.result

    private fun assertTapped(result: ClientResult) {
        assertEquals(CommandResult.Tapped::class, successOf(result)?.let { it::class }, "Tap answered $result")
    }
}
