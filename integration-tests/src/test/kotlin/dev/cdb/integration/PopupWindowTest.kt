@file:OptIn(InternalCdbApi::class)

package dev.cdb.integration

import dev.cdb.client.InternalCdbApi
import dev.cdb.protocol.request.Command
import dev.cdb.protocol.request.WaitCondition
import dev.cdb.protocol.request.WindowSelector
import dev.cdb.protocol.response.CommandResult
import dev.cdb.protocol.response.WaitOutcome
import dev.cdb.protocol.tree.LayerKind
import dev.cdb.protocol.tree.NodeLayer
import dev.cdb.protocol.window.WindowInfo
import dev.cdb.protocol.window.WindowKind
import dev.cdb.protocol.window.WindowState
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertInstanceOf
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.io.TempDir
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.MethodSource
import java.nio.file.Path

private const val LAYER_TYPE_PROPERTY = "compose.layers.type"
private const val WINDOW_LAYER_TYPE = "WINDOW"
private const val MAIN_WINDOW_INDEX = 0
private const val OFF_SCREEN_LIMIT = -10_000.0
private val windowLayerOptions = SampleAppOptions(systemProperties = mapOf(LAYER_TYPE_PROPERTY to WINDOW_LAYER_TYPE))

class PopupWindowTest {
    @ParameterizedTest
    @MethodSource(LAYER_TYPE_SAMPLE_APPS_SOURCE)
    fun `lists the popup as a window of its own`(
        sample: SampleAppBuild,
        @TempDir cdbHome: Path,
    ) {
        val (popupWindow, renameLayer) =
            SampleAppProcess.start(sample, cdbHome, windowLayerOptions).use { app ->
                val rename = openActionsMenu(app)
                listWindows(app).single { window -> window.index == rename.windowIndex } to rename.layer
            }

        assertEquals(WindowKind.WINDOW to MAIN_WINDOW_INDEX, popupWindow.kind to popupWindow.ownerIndex)
        assertEquals(NodeLayer(1, LayerKind.POPUP), renameLayer)
    }

    @ParameterizedTest
    @MethodSource(LAYER_TYPE_SAMPLE_APPS_SOURCE)
    fun `keeps the popup window off screen and unfocused`(
        sample: SampleAppBuild,
        @TempDir cdbHome: Path,
    ) {
        val popupWindow =
            SampleAppProcess.start(sample, cdbHome, windowLayerOptions).use { app ->
                val rename = openActionsMenu(app)
                listWindows(app).single { window -> window.index == rename.windowIndex }
            }

        val isOffScreen = popupWindow.bounds.x < OFF_SCREEN_LIMIT && popupWindow.bounds.y < OFF_SCREEN_LIMIT
        assertTrue(isOffScreen, "Window: $popupWindow")
        assertFalse(WindowState.FOCUSED in popupWindow.states, "Window: $popupWindow")
    }

    @ParameterizedTest
    @MethodSource(LAYER_TYPE_SAMPLE_APPS_SOURCE)
    fun `taps an item of a popup in its own window`(
        sample: SampleAppBuild,
        @TempDir cdbHome: Path,
    ) {
        val outcome =
            SampleAppProcess.start(sample, cdbHome, windowLayerOptions).use { app ->
                openActionsMenu(app)
                app.client.send(tapText(RENAME_ITEM))
                val inMainWindow = WaitOptions(window = WindowSelector.ByIndex(MAIN_WINDOW_INDEX))
                waitedOf(app.client.send(waitFor(WaitCondition.Appears(byText(LAST_ACTION_RENAME)), inMainWindow)))
            }

        assertInstanceOf(WaitOutcome.Found::class.java, outcome, "Outcome: $outcome")
    }

    private fun listWindows(app: SampleAppProcess): List<WindowInfo> {
        val result = successOf(app.client.send(Command.ListWindows))
        return checkNotNull(result as? CommandResult.WindowList) { "List windows answered $result" }.windows
    }
}
