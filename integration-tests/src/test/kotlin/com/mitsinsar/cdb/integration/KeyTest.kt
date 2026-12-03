@file:OptIn(InternalCdbApi::class)

package com.mitsinsar.cdb.integration

import com.mitsinsar.cdb.client.InternalCdbApi
import com.mitsinsar.cdb.protocol.request.Command
import com.mitsinsar.cdb.protocol.request.KeyModifier
import com.mitsinsar.cdb.protocol.request.KeyName
import com.mitsinsar.cdb.protocol.request.KeyPress
import com.mitsinsar.cdb.protocol.request.WaitCondition
import com.mitsinsar.cdb.protocol.response.WaitOutcome
import com.mitsinsar.cdb.protocol.tree.NodeState
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.io.TempDir
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.MethodSource
import java.nio.file.Path

private const val TYPED_TEXT = "hello"
private const val NEXT_FOCUSABLE_DESCRIPTION = "Settings"
private const val FOCUS_MOVE_TIMEOUT_MS = 5_000L

class KeyTest {
    @ParameterizedTest
    @MethodSource(SAMPLE_APPS_SOURCE)
    fun `presses enter on the search field`(
        sample: SampleAppBuild,
        @TempDir cdbHome: Path,
    ) {
        val result =
            withSearchField(sample, cdbHome) { app ->
                app.client.send(typeInto(TYPED_TEXT, byText(SEARCH_FIELD_NAME)))
                val pressed = app.client.send(pressKeys(byText(SEARCH_FIELD_NAME), KeyName.ENTER))
                pressed to app.client.send(waitFor(WaitCondition.Appears(byText("Searched: $TYPED_TEXT"))))
            }

        assertTrue(
            waitedOf(result.second) is WaitOutcome.Found,
            "Key answered ${result.first}; wait answered ${result.second}",
        )
    }

    @ParameterizedTest
    @MethodSource(SAMPLE_APPS_SOURCE)
    fun `moves focus with tab`(
        sample: SampleAppBuild,
        @TempDir cdbHome: Path,
    ) {
        val focusedDescription =
            withSearchField(sample, cdbHome) { app ->
                app.client.send(typeInto(TYPED_TEXT, byText(SEARCH_FIELD_NAME)))
                app.client.send(pressKeys(target = null, KeyName.TAB))
                awaitValue(FOCUS_MOVE_TIMEOUT_MS) { focusedDescriptionOtherThan(app, SEARCH_FIELD_NAME) }
            }

        assertEquals(NEXT_FOCUSABLE_DESCRIPTION, focusedDescription)
    }

    @ParameterizedTest
    @MethodSource(SAMPLE_APPS_SOURCE)
    fun `types the letter of a pressed key once into the focused field`(
        sample: SampleAppBuild,
        @TempDir cdbHome: Path,
    ) {
        val value = valueAfterPressing(sample, cdbHome, PressAndTyped(KeyPress(KeyName.A), "a"))

        assertEquals(TYPED_TEXT + "a", value)
    }

    @ParameterizedTest
    @MethodSource(SAMPLE_APPS_SOURCE)
    fun `types the upper case letter once when shift is held`(
        sample: SampleAppBuild,
        @TempDir cdbHome: Path,
    ) {
        val shiftY = KeyPress(KeyName.Y, setOf(KeyModifier.SHIFT))

        val value = valueAfterPressing(sample, cdbHome, PressAndTyped(shiftY, "Y"))

        assertEquals(TYPED_TEXT + "Y", value)
    }

    private fun valueAfterPressing(
        sample: SampleAppBuild,
        cdbHome: Path,
        press: PressAndTyped,
    ): String? =
        withSearchField(sample, cdbHome) { app ->
            app.client.send(typeInto(TYPED_TEXT, byText(SEARCH_FIELD_NAME)))
            awaitFieldValue(app, SEARCH_FIELD_NAME, TYPED_TEXT)
            app.client.send(Command.Key(listOf(press.keyPress), target = null, window = null))
            awaitFieldValue(app, SEARCH_FIELD_NAME, TYPED_TEXT + press.typed)
            app.client.send(waitFor(WaitCondition.Idle))
            readNamedValue(app, SEARCH_FIELD_NAME)
        }

    // Compose 1.5 leaves the icon button's name empty and gives it the icon's description.
    private fun focusedDescriptionOtherThan(
        app: SampleAppProcess,
        name: String,
    ): String? =
        dumpNodes(app)
            .firstOrNull { node -> NodeState.FOCUSED in node.states && node.name != name }
            ?.description
}

private data class PressAndTyped(
    val keyPress: KeyPress,
    val typed: String,
)
