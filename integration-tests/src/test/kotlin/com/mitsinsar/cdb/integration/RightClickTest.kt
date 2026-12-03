@file:OptIn(InternalCdbApi::class)

package com.mitsinsar.cdb.integration

import com.mitsinsar.cdb.client.InternalCdbApi
import com.mitsinsar.cdb.client.connection.ClientResult
import com.mitsinsar.cdb.protocol.request.Command
import com.mitsinsar.cdb.protocol.request.TapTarget
import com.mitsinsar.cdb.protocol.request.TextMatch
import com.mitsinsar.cdb.protocol.response.CommandResult
import com.mitsinsar.cdb.protocol.response.Response
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.io.TempDir
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.MethodSource
import java.nio.file.Path

private const val CONTEXT_MENU_TIMEOUT_MS = 10_000L

class RightClickTest {
    @ParameterizedTest
    @MethodSource(SAMPLE_APPS_SOURCE)
    fun `opens the context menu when an element is right-clicked`(
        sample: SampleAppBuild,
        @TempDir cdbHome: Path,
    ) {
        val hasMenuItem =
            SampleAppProcess.start(sample, cdbHome).use { app ->
                awaitNamedNode(app, RIGHT_CLICK_TEXT)
                assertRightClicked(app.client.send(rightClickByText(RIGHT_CLICK_TEXT)))
                awaitCondition(CONTEXT_MENU_TIMEOUT_MS) { dumpNodes(app).any { node -> node.name == COPY_ROW_ITEM } }
            }

        assertTrue(hasMenuItem, "No \"$COPY_ROW_ITEM\" within $CONTEXT_MENU_TIMEOUT_MS ms of right-clicking")
    }

    private fun assertRightClicked(result: ClientResult) {
        val outcome = (result as? ClientResult.Answered)?.outcome
        val isRightClicked = (outcome as? Response.Outcome.Success)?.result is CommandResult.RightClicked
        assertTrue(isRightClicked, "Right-click answered $result")
    }

    private fun rightClickByText(text: String): Command.RightClick =
        Command.RightClick(TapTarget.ByText(text, TextMatch.EXACT, index = null), window = null)
}
