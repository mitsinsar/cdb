@file:OptIn(InternalCdbApi::class)

package com.mitsinsar.cdb.integration

import com.mitsinsar.cdb.client.InternalCdbApi
import com.mitsinsar.cdb.protocol.request.WaitCondition
import com.mitsinsar.cdb.protocol.request.WindowSelector
import com.mitsinsar.cdb.protocol.response.WaitOutcome
import com.mitsinsar.cdb.protocol.tree.LayerKind
import com.mitsinsar.cdb.protocol.tree.NodeLayer
import com.mitsinsar.cdb.protocol.window.WindowInfo
import com.mitsinsar.cdb.protocol.window.WindowKind
import com.mitsinsar.cdb.protocol.window.WindowState
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertInstanceOf
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Assumptions.assumeFalse
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.io.TempDir
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.MethodSource
import java.nio.file.Path

private const val LAYER_TYPE_PROPERTY = "compose.layers.type"
private const val WINDOW_LAYER_TYPE = "WINDOW"
private const val MAIN_WINDOW_INDEX = 0
private const val OFF_SCREEN_LIMIT = -10_000.0
private const val LINUX_OS_NAME_PREFIX = "Linux"
private val isLinux = System.getProperty("os.name").startsWith(LINUX_OS_NAME_PREFIX)
private val windowLayerOptions = SampleAppOptions(systemProperties = mapOf(LAYER_TYPE_PROPERTY to WINDOW_LAYER_TYPE))

class PopupWindowTest {
    // On GitHub's Windows runners the sample crashes inside Compose's renderer (skiko-windows-x64.dll, an access
    // violation) as soon as a popup opens in its own window, so there is nothing for cdb to read.
    @BeforeEach
    fun skipWhereThePopupWindowCrashesTheApp() {
        assumeFalse(isWindowsHost, "Compose's renderer crashes when a popup opens in its own window on Windows")
    }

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
    fun `keeps the popup window off screen`(
        sample: SampleAppBuild,
        @TempDir cdbHome: Path,
    ) {
        val popupWindow = openPopupWindow(sample, cdbHome)

        val isOffScreen = popupWindow.bounds.x < OFF_SCREEN_LIMIT && popupWindow.bounds.y < OFF_SCREEN_LIMIT
        assertTrue(isOffScreen, "Window: $popupWindow")
    }

    @ParameterizedTest
    @MethodSource(LAYER_TYPE_SAMPLE_APPS_SOURCE)
    fun `leaves the popup window unfocused`(
        sample: SampleAppBuild,
        @TempDir cdbHome: Path,
    ) {
        assumeFalse(isLinux, "Under X without a window manager, as in CI, any window that can take focus gets it")

        val popupWindow = openPopupWindow(sample, cdbHome)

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

    private fun openPopupWindow(
        sample: SampleAppBuild,
        cdbHome: Path,
    ): WindowInfo =
        SampleAppProcess.start(sample, cdbHome, windowLayerOptions).use { app ->
            val rename = openActionsMenu(app)
            listWindows(app).single { window -> window.index == rename.windowIndex }
        }
}
