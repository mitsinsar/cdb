@file:OptIn(InternalCdbApi::class)

package com.mitsinsar.cdb.integration

import com.mitsinsar.cdb.client.InternalCdbApi
import com.mitsinsar.cdb.client.connection.ClientResult
import com.mitsinsar.cdb.protocol.request.Command
import com.mitsinsar.cdb.protocol.request.TapTarget
import com.mitsinsar.cdb.protocol.request.TextMatch
import com.mitsinsar.cdb.protocol.response.AgentError
import com.mitsinsar.cdb.protocol.response.CommandResult
import com.mitsinsar.cdb.protocol.response.Response
import com.mitsinsar.cdb.protocol.tree.UiNode
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertInstanceOf
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.io.TempDir
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.MethodSource
import java.nio.file.Path

private const val FIRST_THREE_ROWS = "^Row [1-3]$"
private const val CHECK_BOX_ROLE = "check box"
private const val PASSWORD_FIELD_NAME = "Password"
private const val PREFILLED_PASSWORD = "hunter2"

class FindTest {
    @ParameterizedTest
    @MethodSource(SAMPLE_APPS_SOURCE)
    fun `finds every row matching a regex`(
        sample: SampleAppBuild,
        @TempDir cdbHome: Path,
    ) {
        val names =
            SampleAppProcess.start(sample, cdbHome).use { app ->
                awaitNamedNode(app, REMEMBER_TEXT)
                found(app, TapTarget.ByText(FIRST_THREE_ROWS, TextMatch.REGEX, index = null)).map { node -> node.name }
            }

        assertEquals(listOf("Row 1", "Row 2", "Row 3"), names)
    }

    @ParameterizedTest
    @MethodSource(SAMPLE_APPS_SOURCE)
    fun `finds the check box by role`(
        sample: SampleAppBuild,
        @TempDir cdbHome: Path,
    ) {
        val tags =
            SampleAppProcess.start(sample, cdbHome).use { app ->
                awaitNamedNode(app, REMEMBER_TEXT)
                found(app, TapTarget.ByRole(CHECK_BOX_ROLE, index = null)).map { node -> node.testTag }
            }

        assertEquals(listOf(REMEMBER_TAG), tags)
    }

    @ParameterizedTest
    @MethodSource(SAMPLE_APPS_SOURCE)
    fun `masks a password field it finds`(
        sample: SampleAppBuild,
        @TempDir cdbHome: Path,
    ) {
        val values =
            SampleAppProcess.start(sample, cdbHome).use { app ->
                awaitNamedNode(app, REMEMBER_TEXT)
                found(app, TapTarget.ByText(PASSWORD_FIELD_NAME, TextMatch.EXACT, index = null))
                    .map { node -> node.value }
            }

        assertTrue(values.none { value -> value?.contains(PREFILLED_PASSWORD) == true }, "Values found: $values")
        assertEquals(1, values.size)
    }

    @ParameterizedTest
    @MethodSource(SAMPLE_APPS_SOURCE)
    fun `finds no line its column does not show`(
        sample: SampleAppBuild,
        @TempDir cdbHome: Path,
    ) {
        val result =
            SampleAppProcess.start(sample, cdbHome).use { app ->
                awaitNamedNode(app, REMEMBER_TEXT)
                app.client.send(Command.Find(TapTarget.ByText(LAST_LINE_TEXT, TextMatch.EXACT, null), window = null))
            }

        assertInstanceOf(AgentError.NotFound::class.java, errorOf(result), "Result: $result")
    }

    private fun found(
        app: SampleAppProcess,
        target: TapTarget,
    ): List<UiNode> {
        val result = app.client.send(Command.Find(target, window = null))
        val outcome = (result as? ClientResult.Answered)?.outcome as? Response.Outcome.Success
        return (outcome?.result as? CommandResult.Matches)?.nodes ?: error("Find answered $result")
    }
}
