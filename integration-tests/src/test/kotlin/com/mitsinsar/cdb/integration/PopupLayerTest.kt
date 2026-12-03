@file:OptIn(InternalCdbApi::class)

package com.mitsinsar.cdb.integration

import com.mitsinsar.cdb.client.InternalCdbApi
import com.mitsinsar.cdb.protocol.request.Command
import com.mitsinsar.cdb.protocol.request.TapTarget
import com.mitsinsar.cdb.protocol.request.WaitCondition
import com.mitsinsar.cdb.protocol.response.CommandResult
import com.mitsinsar.cdb.protocol.tree.Bounds
import com.mitsinsar.cdb.protocol.tree.LayerKind
import com.mitsinsar.cdb.protocol.tree.NodeLayer
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.io.TempDir
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.MethodSource
import java.awt.image.BufferedImage
import java.io.ByteArrayInputStream
import java.nio.file.Path
import java.util.Base64
import javax.imageio.ImageIO

private const val MIN_CHANGED_SHARE = 0.1
private const val INCREMENT_BUTTON_NAME = "Increment"
private val firstPopupLayer = NodeLayer(1, LayerKind.POPUP)
private val firstDialogLayer = NodeLayer(1, LayerKind.DIALOG)

class PopupLayerTest {
    @ParameterizedTest
    @MethodSource(SAMPLE_APPS_SOURCE)
    fun `marks the open menu as popup layer one`(
        sample: SampleAppBuild,
        @TempDir cdbHome: Path,
    ) {
        val layers =
            SampleAppProcess.start(sample, cdbHome).use { app ->
                openActionsMenu(app)
                layersNamed(app, RENAME_ITEM, ARCHIVE_ITEM)
            }

        assertEquals(listOf(firstPopupLayer, firstPopupLayer), layers)
    }

    @ParameterizedTest
    @MethodSource(SAMPLE_APPS_SOURCE)
    fun `marks the tooltip as a popup layer`(
        sample: SampleAppBuild,
        @TempDir cdbHome: Path,
    ) {
        val tooltip =
            SampleAppProcess.start(sample, cdbHome).use { app ->
                awaitNamedNode(app, RIGHT_CLICK_TEXT)
                app.client.send(Command.Hover(TapTarget.ByTag(HOVER_TARGET_TAG, index = null), window = null))
                awaitNamedNode(app, SETTINGS_TOOLTIP_TEXT)
            }

        assertEquals(LayerKind.POPUP, tooltip.layer?.kind, "Tooltip: $tooltip")
    }

    @ParameterizedTest
    @MethodSource(SAMPLE_APPS_SOURCE)
    fun `marks the context menu as a popup layer`(
        sample: SampleAppBuild,
        @TempDir cdbHome: Path,
    ) {
        val menuItem =
            SampleAppProcess.start(sample, cdbHome).use { app ->
                awaitNamedNode(app, RIGHT_CLICK_TEXT)
                app.client.send(Command.RightClick(byText(RIGHT_CLICK_TEXT), window = null))
                awaitNamedNode(app, COPY_ROW_ITEM)
            }

        assertEquals(LayerKind.POPUP, menuItem.layer?.kind, "Menu item: $menuItem")
    }

    @ParameterizedTest
    @MethodSource(SAMPLE_APPS_SOURCE)
    fun `marks the open dialog as dialog layer one`(
        sample: SampleAppBuild,
        @TempDir cdbHome: Path,
    ) {
        val layers =
            SampleAppProcess.start(sample, cdbHome).use { app ->
                openRemoveDialog(app)
                layersNamed(app, REMOVE_BUTTON, KEEP_BUTTON, REASON_LABEL)
            }

        assertEquals(List(3) { firstDialogLayer }, layers)
    }

    @ParameterizedTest
    @MethodSource(SAMPLE_APPS_SOURCE)
    fun `leaves the window's content outside any layer`(
        sample: SampleAppBuild,
        @TempDir cdbHome: Path,
    ) {
        val layers =
            SampleAppProcess.start(sample, cdbHome).use { app ->
                openActionsMenu(app)
                layersNamed(app, INCREMENT_BUTTON_NAME, ACTIONS_TEXT)
            }

        assertEquals(listOf(null, null), layers)
    }

    @ParameterizedTest
    @MethodSource(SAMPLE_APPS_SOURCE)
    fun `draws the open menu into the window's picture`(
        sample: SampleAppBuild,
        @TempDir cdbHome: Path,
    ) {
        val changedShare =
            SampleAppProcess.start(sample, cdbHome).use { app ->
                awaitNamedNode(app, ACTIONS_TEXT)
                val closed = idleScreenshot(app)
                val renameBounds = openActionsMenu(app).bounds
                val open = idleScreenshot(app)
                changedShareInside(closed, open, scaled(renameBounds, open.scale))
            }

        assertTrue(changedShare >= MIN_CHANGED_SHARE, "Changed share inside Rename: $changedShare")
    }

    private fun layersNamed(
        app: SampleAppProcess,
        vararg names: String,
    ): List<NodeLayer?> {
        val nodes = dumpNodes(app)
        return names.map { name -> nodes.first { node -> node.name == name }.layer }
    }

    private fun idleScreenshot(app: SampleAppProcess): CommandResult.ScreenshotResult {
        app.client.send(waitFor(WaitCondition.Idle))
        val result = successOf(app.client.send(Command.Screenshot(window = null, withTree = false)))
        return checkNotNull(result as? CommandResult.ScreenshotResult) { "Screenshot answered $result" }
    }

    private fun scaled(
        bounds: Bounds,
        scale: Double,
    ): Bounds = Bounds(bounds.x * scale, bounds.y * scale, bounds.width * scale, bounds.height * scale)

    private fun changedShareInside(
        closed: CommandResult.ScreenshotResult,
        open: CommandResult.ScreenshotResult,
        area: Bounds,
    ): Double {
        val closedImage = decodePng(closed.pngBase64)
        val openImage = decodePng(open.pngBase64)
        val pixels =
            (area.y.toInt() until (area.y + area.height).toInt()).flatMap { row ->
                (area.x.toInt() until (area.x + area.width).toInt()).map { column -> column to row }
            }
        val changed = pixels.count { (column, row) -> closedImage.getRGB(column, row) != openImage.getRGB(column, row) }
        return changed.toDouble() / pixels.size
    }

    private fun decodePng(pngBase64: String): BufferedImage =
        ImageIO.read(ByteArrayInputStream(Base64.getDecoder().decode(pngBase64)))
}
