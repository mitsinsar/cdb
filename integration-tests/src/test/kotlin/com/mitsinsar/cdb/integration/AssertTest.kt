@file:OptIn(InternalCdbApi::class)

package com.mitsinsar.cdb.integration

import com.mitsinsar.cdb.client.InternalCdbApi
import com.mitsinsar.cdb.client.connection.ClientResult
import com.mitsinsar.cdb.protocol.request.Command
import com.mitsinsar.cdb.protocol.request.ElementCheck
import com.mitsinsar.cdb.protocol.request.TapTarget
import com.mitsinsar.cdb.protocol.request.TextMatch
import com.mitsinsar.cdb.protocol.response.AgentError
import com.mitsinsar.cdb.protocol.response.CommandResult
import com.mitsinsar.cdb.protocol.response.Response
import com.mitsinsar.cdb.protocol.tree.NodeState
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertInstanceOf
import org.junit.jupiter.api.Assertions.assertNotNull
import org.junit.jupiter.api.io.TempDir
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.MethodSource
import java.nio.file.Path

private const val TYPED_TEXT = "hello"

class AssertTest {
    @ParameterizedTest
    @MethodSource(SAMPLE_APPS_SOURCE)
    fun `asserts the locked button is disabled`(
        sample: SampleAppBuild,
        @TempDir cdbHome: Path,
    ) {
        val result = assertOnReadyApp(sample, cdbHome, assertCommand(byText(LOCKED_TEXT), isDisabled))

        assertEquals(LOCKED_TEXT, assertedNameOf(result), "Result: $result")
    }

    @ParameterizedTest
    @MethodSource(SAMPLE_APPS_SOURCE)
    fun `fails asserting the check box is checked`(
        sample: SampleAppBuild,
        @TempDir cdbHome: Path,
    ) {
        val isChecked = ElementCheck.HasState(NodeState.CHECKED, isExpected = true)

        val result =
            assertOnReadyApp(sample, cdbHome, assertCommand(TapTarget.ByTag(REMEMBER_TAG, index = null), isChecked))

        val error = errorOf(result) as? AgentError.CheckFailed
        assertEquals(isChecked, error?.check, "Result: $result")
        assertEquals(REMEMBER_TAG, error?.node?.testTag, "Result: $result")
    }

    @ParameterizedTest
    @MethodSource(SAMPLE_APPS_SOURCE)
    fun `asserts the search field value after typing`(
        sample: SampleAppBuild,
        @TempDir cdbHome: Path,
    ) {
        val result =
            withSearchField(sample, cdbHome) { app ->
                app.client.send(typeInto(TYPED_TEXT, byText(SEARCH_FIELD_NAME)))
                awaitFieldValue(app, SEARCH_FIELD_NAME, TYPED_TEXT)
                app.client.send(
                    assertCommand(byText(SEARCH_FIELD_NAME), ElementCheck.HasValue(TYPED_TEXT, TextMatch.EXACT)),
                )
            }

        assertInstanceOf(CommandResult.Asserted::class.java, successOf(result), "Result: $result")
    }

    @ParameterizedTest
    @MethodSource(SAMPLE_APPS_SOURCE)
    fun `answers not found with closest names for a missing element`(
        sample: SampleAppBuild,
        @TempDir cdbHome: Path,
    ) {
        val result = assertOnReadyApp(sample, cdbHome, assertCommand(byText("Lockd"), isDisabled))

        val closest = (errorOf(result) as? AgentError.NotFound)?.closest
        assertEquals(LOCKED_TEXT, closest?.first(), "Result: $result")
    }

    @ParameterizedTest
    @MethodSource(SAMPLE_APPS_SOURCE)
    fun `counts a line its column does not show as gone`(
        sample: SampleAppBuild,
        @TempDir cdbHome: Path,
    ) {
        val result = assertOnReadyApp(sample, cdbHome, assertCommand(byText(LAST_LINE_TEXT), ElementCheck.Gone))

        assertInstanceOf(CommandResult.Asserted::class.java, successOf(result), "Result: $result")
    }

    private val isDisabled = ElementCheck.HasState(NodeState.ENABLED, isExpected = false)

    private fun assertOnReadyApp(
        sample: SampleAppBuild,
        cdbHome: Path,
        command: Command.Assert,
    ): ClientResult =
        SampleAppProcess.start(sample, cdbHome).use { app ->
            awaitNamedNode(app, LOCKED_TEXT)
            app.client.send(command)
        }

    private fun assertCommand(
        target: TapTarget,
        check: ElementCheck,
    ) = Command.Assert(target, check, window = null)

    private fun assertedNameOf(result: ClientResult): String? {
        val outcome = (result as? ClientResult.Answered)?.outcome as? Response.Outcome.Success
        val asserted = outcome?.result as? CommandResult.Asserted
        assertNotNull(asserted, "Result: $result")
        return asserted?.node?.name
    }
}
