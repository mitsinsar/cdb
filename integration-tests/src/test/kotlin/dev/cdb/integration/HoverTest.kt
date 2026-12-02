@file:OptIn(InternalCdbApi::class)

package dev.cdb.integration

import dev.cdb.client.InternalCdbApi
import dev.cdb.client.connection.ClientResult
import dev.cdb.protocol.request.Command
import dev.cdb.protocol.request.TapTarget
import dev.cdb.protocol.response.CommandResult
import dev.cdb.protocol.response.Response
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.io.TempDir
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.MethodSource
import java.nio.file.Path

private const val TOOLTIP_TIMEOUT_MS = 10_000L

class HoverTest {
    @ParameterizedTest
    @MethodSource(SAMPLE_APPS_SOURCE)
    fun `shows the tooltip when an element is hovered`(
        sample: SampleAppBuild,
        @TempDir cdbHome: Path,
    ) {
        val hasTooltip =
            SampleAppProcess.start(sample, cdbHome).use { app ->
                awaitNamedNode(app, RIGHT_CLICK_TEXT)
                assertHovered(app.client.send(hoverByTag(HOVER_TARGET_TAG)))
                awaitCondition(TOOLTIP_TIMEOUT_MS) { dumpNodes(app).any { node -> node.name == SETTINGS_TOOLTIP_TEXT } }
            }

        assertTrue(hasTooltip, "No \"$SETTINGS_TOOLTIP_TEXT\" within $TOOLTIP_TIMEOUT_MS ms of hovering")
    }

    private fun assertHovered(result: ClientResult) {
        val outcome = (result as? ClientResult.Answered)?.outcome
        val isHovered = (outcome as? Response.Outcome.Success)?.result is CommandResult.Hovered
        assertTrue(isHovered, "Hover answered $result")
    }

    private fun hoverByTag(tag: String): Command.Hover =
        Command.Hover(TapTarget.ByTag(tag, index = null), window = null)
}
