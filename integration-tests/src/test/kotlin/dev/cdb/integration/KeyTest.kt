package dev.cdb.integration

import dev.cdb.protocol.request.KeyName
import dev.cdb.protocol.request.WaitCondition
import dev.cdb.protocol.response.WaitOutcome
import dev.cdb.protocol.tree.NodeState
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
                awaitTreeAfterFocusChange(app)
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

    // Compose 1.5 leaves the icon button's name empty and gives it the icon's description.
    private fun focusedDescriptionOtherThan(
        app: SampleAppProcess,
        name: String,
    ): String? =
        dumpNodes(app)
            .firstOrNull { node -> NodeState.FOCUSED in node.states && node.name != name }
            ?.description
}
