@file:OptIn(InternalCdbApi::class)

package com.mitsinsar.cdb.integration

import com.mitsinsar.cdb.client.InternalCdbApi
import com.mitsinsar.cdb.protocol.request.Command
import com.mitsinsar.cdb.protocol.request.WaitCondition
import com.mitsinsar.cdb.protocol.response.AgentError
import com.mitsinsar.cdb.protocol.response.CommandResult
import com.mitsinsar.cdb.protocol.response.WaitOutcome
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.io.TempDir
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.MethodSource
import java.nio.file.Path

private const val TYPED_TEXT = "hello"
private const val PASSWORD_FIELD_NAME = "Password"
private const val TYPED_PASSWORD = "typed-secret"
private const val PREFILLED_PASSWORD = "hunter2"
private const val MASKED_VALUE = "***"
private const val LONG_TEXT_LENGTH = 200
private const val LONG_TEXT_PATTERN = "abcdefghij"
private const val UNFOCUSABLE_LABEL_NAME = "Count: 0"
private const val NOT_FOCUSED_MESSAGE = "The label \"Count: 0\" did not take keyboard focus"
private const val NO_FOCUS_MESSAGE = "No element has keyboard focus; name an element to type into"

class TypeTest {
    @ParameterizedTest
    @MethodSource(SAMPLE_APPS_SOURCE)
    fun `types into the search field when it is the target`(
        sample: SampleAppBuild,
        @TempDir cdbHome: Path,
    ) {
        val value =
            withSearchField(sample, cdbHome) { app ->
                app.client.send(typeInto(TYPED_TEXT, byText(SEARCH_FIELD_NAME)))
                awaitFieldValue(app, SEARCH_FIELD_NAME, TYPED_TEXT)
            }

        assertEquals(TYPED_TEXT, value)
    }

    @ParameterizedTest
    @MethodSource(SAMPLE_APPS_SOURCE)
    fun `types into the focused field without a target`(
        sample: SampleAppBuild,
        @TempDir cdbHome: Path,
    ) {
        val (typed, value) =
            withSearchField(sample, cdbHome) { app ->
                app.client.send(tapText(SEARCH_FIELD_NAME))
                val typed = app.client.send(typeInto(TYPED_TEXT, target = null))
                typed to awaitFieldValue(app, SEARCH_FIELD_NAME, TYPED_TEXT)
            }

        assertEquals(TYPED_TEXT, value, "Type answered $typed")
    }

    @ParameterizedTest
    @MethodSource(SAMPLE_APPS_SOURCE)
    fun `refuses to type when the target cannot take focus`(
        sample: SampleAppBuild,
        @TempDir cdbHome: Path,
    ) {
        val (value, result) =
            withSearchField(sample, cdbHome) { app ->
                app.client.send(typeInto(TYPED_TEXT, byText(SEARCH_FIELD_NAME)))
                awaitFieldValue(app, SEARCH_FIELD_NAME, TYPED_TEXT)
                val result = app.client.send(typeInto("more", byText(UNFOCUSABLE_LABEL_NAME)))
                awaitFieldValue(app, SEARCH_FIELD_NAME, TYPED_TEXT) to result
            }

        assertEquals(AgentError.BadRequest(NOT_FOCUSED_MESSAGE), errorOf(result), "Result: $result")
        assertEquals(TYPED_TEXT, value)
    }

    @ParameterizedTest
    @MethodSource(SAMPLE_APPS_SOURCE)
    fun `reports no focus when nothing has keyboard focus`(
        sample: SampleAppBuild,
        @TempDir cdbHome: Path,
    ) {
        val result = withSearchField(sample, cdbHome) { app -> app.client.send(typeInto(TYPED_TEXT, target = null)) }

        assertEquals(AgentError.BadRequest(NO_FOCUS_MESSAGE), errorOf(result), "Result: $result")
    }

    @ParameterizedTest
    @MethodSource(SAMPLE_APPS_SOURCE)
    fun `types accented letters and emoji intact`(
        sample: SampleAppBuild,
        @TempDir cdbHome: Path,
    ) {
        val text = "Crème brûlée 😀"
        val value =
            withSearchField(sample, cdbHome) { app ->
                app.client.send(typeInto(text, byText(SEARCH_FIELD_NAME)))
                awaitFieldValue(app, SEARCH_FIELD_NAME, text)
            }

        assertEquals(text, value)
    }

    @ParameterizedTest
    @MethodSource(SAMPLE_APPS_SOURCE)
    fun `presses enter for a newline`(
        sample: SampleAppBuild,
        @TempDir cdbHome: Path,
    ) {
        val result =
            withSearchField(sample, cdbHome) { app ->
                app.client.send(typeInto("$TYPED_TEXT\n", byText(SEARCH_FIELD_NAME)))
                app.client.send(waitFor(WaitCondition.Appears(byText("Searched: $TYPED_TEXT"))))
            }

        assertTrue(waitedOf(result) is WaitOutcome.Found, "Result: $result")
    }

    @ParameterizedTest
    @MethodSource(SAMPLE_APPS_SOURCE)
    fun `clears the field before typing`(
        sample: SampleAppBuild,
        @TempDir cdbHome: Path,
    ) {
        val (value, result) =
            withSearchField(sample, cdbHome) { app ->
                app.client.send(typeInto("first", byText(SEARCH_FIELD_NAME)))
                awaitFieldValue(app, SEARCH_FIELD_NAME, "first")
                val clearAndType = Command.Type("second", byText(SEARCH_FIELD_NAME), window = null, clear = true)
                val result = app.client.send(clearAndType)
                awaitFieldValue(app, SEARCH_FIELD_NAME, "second") to result
            }

        assertEquals("second", value, "Type answered $result")
    }

    @ParameterizedTest
    @MethodSource(SAMPLE_APPS_SOURCE)
    fun `types a long text in several steps`(
        sample: SampleAppBuild,
        @TempDir cdbHome: Path,
    ) {
        val text = LONG_TEXT_PATTERN.repeat(LONG_TEXT_LENGTH / LONG_TEXT_PATTERN.length)
        val value =
            withSearchField(sample, cdbHome) { app ->
                app.client.send(typeInto(text, byText(SEARCH_FIELD_NAME)))
                awaitFieldValue(app, SEARCH_FIELD_NAME, text)
            }

        assertEquals(text, value)
    }

    @ParameterizedTest
    @MethodSource(SAMPLE_APPS_SOURCE)
    fun `never returns the typed text for a password field`(
        sample: SampleAppBuild,
        @TempDir cdbHome: Path,
    ) {
        val result =
            withSearchField(sample, cdbHome) { app ->
                app.client.send(typeInto(TYPED_PASSWORD, byText(PASSWORD_FIELD_NAME)))
            }

        val typed = successOf(result) as? CommandResult.Typed
        assertEquals(MASKED_VALUE, typed?.node?.value, "Result: $result")
        assertFalse(result.toString().contains(PREFILLED_PASSWORD), "Result: $result")
        assertFalse(result.toString().contains(TYPED_PASSWORD), "Result: $result")
    }
}
