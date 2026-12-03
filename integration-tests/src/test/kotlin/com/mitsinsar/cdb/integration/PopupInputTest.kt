@file:OptIn(InternalCdbApi::class)

package com.mitsinsar.cdb.integration

import com.mitsinsar.cdb.client.InternalCdbApi
import com.mitsinsar.cdb.protocol.request.Command
import com.mitsinsar.cdb.protocol.request.ElementCheck
import com.mitsinsar.cdb.protocol.request.TapTarget
import com.mitsinsar.cdb.protocol.request.TextMatch
import com.mitsinsar.cdb.protocol.request.WaitCondition
import com.mitsinsar.cdb.protocol.response.CommandResult
import com.mitsinsar.cdb.protocol.response.WaitOutcome
import com.mitsinsar.cdb.protocol.tree.LayerKind
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertInstanceOf
import org.junit.jupiter.api.io.TempDir
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.MethodSource
import java.nio.file.Path

private const val TYPED_REASON = "spam"
private const val REMOVED_TEXT = "Removed: $TYPED_REASON"
private const val PUSH_BUTTON_ROLE = "push button"
private val removeButton = TapTarget.ByText(REMOVE_BUTTON, TextMatch.EXACT, index = null, role = PUSH_BUTTON_ROLE)

class PopupInputTest {
    @ParameterizedTest
    @MethodSource(SAMPLE_APPS_SOURCE)
    fun `taps a menu item and closes the menu`(
        sample: SampleAppBuild,
        @TempDir cdbHome: Path,
    ) {
        val outcomes =
            SampleAppProcess.start(sample, cdbHome).use { app ->
                openActionsMenu(app)
                app.client.send(tapText(RENAME_ITEM))
                listOf(awaitAppears(app, LAST_ACTION_RENAME), awaitGone(app, RENAME_ITEM))
            }

        assertInstanceOf(WaitOutcome.Found::class.java, outcomes.first(), "Outcomes: $outcomes")
        assertEquals(WaitOutcome.Gone, outcomes.last(), "Outcomes: $outcomes")
    }

    @ParameterizedTest
    @MethodSource(SAMPLE_APPS_SOURCE)
    fun `types into the dialog's field and removes the item`(
        sample: SampleAppBuild,
        @TempDir cdbHome: Path,
    ) {
        val outcomes =
            SampleAppProcess.start(sample, cdbHome).use { app ->
                openRemoveDialog(app)
                app.client.send(typeInto(TYPED_REASON, target = byText(REASON_LABEL)))
                awaitFieldValue(app, REASON_LABEL, TYPED_REASON)
                app.client.send(tapText(REMOVE_BUTTON))
                listOf(awaitAppears(app, REMOVED_TEXT), awaitGone(app, REMOVE_DIALOG_TITLE))
            }

        assertInstanceOf(WaitOutcome.Found::class.java, outcomes.first(), "Outcomes: $outcomes")
        assertEquals(WaitOutcome.Gone, outcomes.last(), "Outcomes: $outcomes")
    }

    @ParameterizedTest
    @MethodSource(SAMPLE_APPS_SOURCE)
    fun `finds the dialog's remove button inside its layer`(
        sample: SampleAppBuild,
        @TempDir cdbHome: Path,
    ) {
        val result =
            SampleAppProcess.start(sample, cdbHome).use { app ->
                openRemoveDialog(app)
                successOf(app.client.send(Command.Find(removeButton, window = null)))
            }

        val layers = (result as? CommandResult.Matches)?.nodes?.map { node -> node.layer?.kind }
        assertEquals(listOf(LayerKind.DIALOG), layers, "Result: $result")
    }

    @ParameterizedTest
    @MethodSource(SAMPLE_APPS_SOURCE)
    fun `asserts the kept label after keeping the item`(
        sample: SampleAppBuild,
        @TempDir cdbHome: Path,
    ) {
        val result =
            SampleAppProcess.start(sample, cdbHome).use { app ->
                openRemoveDialog(app)
                app.client.send(tapText(KEEP_BUTTON))
                awaitGone(app, REMOVE_DIALOG_TITLE)
                successOf(app.client.send(Command.Assert(byText(KEPT_TEXT), ElementCheck.Exists, window = null)))
            }

        assertInstanceOf(CommandResult.Asserted::class.java, result, "Result: $result")
    }

    private fun awaitAppears(
        app: SampleAppProcess,
        name: String,
    ): WaitOutcome? = waitedOf(app.client.send(waitFor(WaitCondition.Appears(byText(name)))))

    private fun awaitGone(
        app: SampleAppProcess,
        name: String,
    ): WaitOutcome? = waitedOf(app.client.send(waitFor(WaitCondition.Gone(byText(name)))))
}
