package com.mitsinsar.cdb.integration

import com.mitsinsar.cdb.protocol.DecodeResult
import com.mitsinsar.cdb.protocol.json.JsonNumber
import com.mitsinsar.cdb.protocol.json.JsonObject
import com.mitsinsar.cdb.protocol.json.JsonString
import com.mitsinsar.cdb.protocol.response.CommandResult
import com.mitsinsar.cdb.protocol.response.CommandResultCodec
import com.mitsinsar.cdb.protocol.tree.Bounds
import com.mitsinsar.cdb.protocol.tree.LayerKind
import com.mitsinsar.cdb.protocol.tree.NodeLayer
import com.mitsinsar.cdb.protocol.tree.UiNode
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.io.TempDir
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.MethodSource
import java.nio.file.Path
import kotlin.math.max
import kotlin.math.min

private const val POPUP_LAYER_WORD = "[popup layer 1]"
private const val DIALOG_KIND = "dialog"
private const val INCREMENT_BUTTON_NAME = "Increment"
private val firstPopupLayer = NodeLayer(1, LayerKind.POPUP)

class CliPopupTest {
    @ParameterizedTest
    @MethodSource(SAMPLE_APPS_SOURCE)
    fun `prints the popup layer beside the menu item`(
        sample: SampleAppBuild,
        @TempDir cdbHome: Path,
    ) {
        val dumped =
            withSearchField(sample, cdbHome) {
                openActionsMenuThroughCli(cdbHome)
                runCli(cdbHome, listOf("dump", "--compact"))
            }

        val renameLine = dumped.stdout.lines().single { line -> line.contains("\"$RENAME_ITEM\"") }
        assertTrue(renameLine.contains(POPUP_LAYER_WORD), "Rename line: $renameLine")
    }

    @ParameterizedTest
    @MethodSource(SAMPLE_APPS_SOURCE)
    fun `lists the menu item first under a point on it`(
        sample: SampleAppBuild,
        @TempDir cdbHome: Path,
    ) {
        val found =
            withSearchField(sample, cdbHome) {
                openActionsMenuThroughCli(cdbHome)
                foundAtCentreOf(cdbHome, RENAME_ITEM)
            }

        assertEquals(RENAME_ITEM, found.first().name, "Found: $found")
        assertEquals(firstPopupLayer, found.first().layer)
    }

    @ParameterizedTest
    @MethodSource(SAMPLE_APPS_SOURCE)
    fun `lists the content element first under a point beside the open menu`(
        sample: SampleAppBuild,
        @TempDir cdbHome: Path,
    ) {
        val found =
            withSearchField(sample, cdbHome) {
                openActionsMenuThroughCli(cdbHome)
                foundAtCentreOf(cdbHome, INCREMENT_BUTTON_NAME)
            }

        assertEquals(INCREMENT_BUTTON_NAME, found.first().name, "Found: $found")
    }

    @ParameterizedTest
    @MethodSource(SAMPLE_APPS_SOURCE)
    fun `lists the content element first under a point beside the tooltip`(
        sample: SampleAppBuild,
        @TempDir cdbHome: Path,
    ) {
        val found =
            withSearchField(sample, cdbHome) {
                runCli(cdbHome, listOf("hover", "--tag", HOVER_TARGET_TAG))
                runCli(cdbHome, listOf("wait", SETTINGS_TOOLTIP_TEXT))
                foundAtCentreOf(cdbHome, INCREMENT_BUTTON_NAME)
            }

        assertEquals(INCREMENT_BUTTON_NAME, found.first().name, "Found: $found")
    }

    @ParameterizedTest
    @MethodSource(SAMPLE_APPS_SOURCE)
    fun `numbers the open menu's items first`(
        sample: SampleAppBuild,
        @TempDir cdbHome: Path,
        @TempDir outputFolder: Path,
    ) {
        val marks = withOpenMenuMarks(sample, cdbHome, outputFolder)

        val layeredFirst = marks.takeWhile(::hasLayer)
        val layeredNames = layeredFirst.map { mark -> mark.fields["name"] }
        assertTrue(layeredNames.containsAll(listOf(JsonString(RENAME_ITEM), JsonString(ARCHIVE_ITEM))), "$marks")
        assertTrue(marks.drop(layeredFirst.size).none(::hasLayer), "Marks: $marks")
    }

    @ParameterizedTest
    @MethodSource(SAMPLE_APPS_SOURCE)
    fun `leaves the elements under the menu unnumbered`(
        sample: SampleAppBuild,
        @TempDir cdbHome: Path,
        @TempDir outputFolder: Path,
    ) {
        val marks = withOpenMenuMarks(sample, cdbHome, outputFolder)

        val menuArea = marks.filter(::hasLayer).map(::boundsOf).reduce(::unionOf)
        val covered = marks.filterNot(::hasLayer).filter { mark -> isInside(boundsOf(mark), menuArea) }
        assertEquals(emptyList<JsonObject>(), covered)
        assertTrue(marks.none { mark -> mark.fields["name"] == JsonString(NOT_REMOVED_TEXT) }, "Marks: $marks")
    }

    @ParameterizedTest
    @MethodSource(SAMPLE_APPS_SOURCE)
    fun `leaves an element unnumbered when the menu covers its centre`(
        sample: SampleAppBuild,
        @TempDir cdbHome: Path,
        @TempDir outputFolder: Path,
    ) {
        val marks = withOpenMenuMarks(sample, cdbHome, outputFolder)

        assertTrue(marks.none { mark -> mark.fields["name"] == JsonString(REMOVE_ITEM_TEXT) }, "Marks: $marks")
    }

    @ParameterizedTest
    @MethodSource(SAMPLE_APPS_SOURCE)
    fun `numbers only the dialog while it is open`(
        sample: SampleAppBuild,
        @TempDir cdbHome: Path,
        @TempDir outputFolder: Path,
    ) {
        val marks =
            withSearchField(sample, cdbHome) {
                runCli(cdbHome, listOf("tap", REMOVE_ITEM_TEXT))
                runCli(cdbHome, listOf("wait", REMOVE_DIALOG_TITLE))
                numberedElementsOf(numberedScreenshot(cdbHome, outputFolder.resolve("dialog.png")))
            }

        assertTrue(marks.isNotEmpty(), "No numbered element")
        assertTrue(marks.all { mark -> layerKindOf(mark) == DIALOG_KIND }, "Marks: $marks")
    }

    @ParameterizedTest
    @MethodSource(SAMPLE_APPS_SOURCE)
    fun `spans the whole window with no menu element but the layer's root`(
        sample: SampleAppBuild,
        @TempDir cdbHome: Path,
    ) {
        val (windowBounds, menuNodes) =
            SampleAppProcess.start(sample, cdbHome).use { app ->
                openActionsMenu(app)
                val nodes = dumpNodes(app)
                nodes.first().bounds to nodes.filter { node -> node.layer != null }
            }

        val spanning = menuNodes.drop(1).filter { node -> node.bounds == windowBounds }
        assertEquals(emptyList<Any>(), spanning, "Menu nodes: $menuNodes")
    }

    private fun openActionsMenuThroughCli(cdbHome: Path) {
        runCli(cdbHome, listOf("tap", ACTIONS_TEXT))
        runCli(cdbHome, listOf("wait", RENAME_ITEM))
        runCli(cdbHome, listOf("wait", "--idle"))
    }

    private fun withOpenMenuMarks(
        sample: SampleAppBuild,
        cdbHome: Path,
        outputFolder: Path,
    ): List<JsonObject> =
        withSearchField(sample, cdbHome) {
            openActionsMenuThroughCli(cdbHome)
            numberedElementsOf(numberedScreenshot(cdbHome, outputFolder.resolve("menu.png")))
        }

    private fun foundAtCentreOf(
        cdbHome: Path,
        name: String,
    ): List<UiNode> {
        val centre = foundNodes(cdbHome, listOf(name)).single().bounds.center
        return foundNodes(cdbHome, listOf("--at", "${centre.x},${centre.y}"))
    }

    private fun foundNodes(
        cdbHome: Path,
        selector: List<String>,
    ): List<UiNode> {
        val printed = runCli(cdbHome, listOf("find") + selector + "--json").stdout.trim()
        val decoded = CommandResultCodec.decode(printed) as DecodeResult.Decoded
        return (decoded.value as CommandResult.Matches).nodes
    }

    private fun hasLayer(mark: JsonObject): Boolean = mark.fields["layer"] != null

    private fun layerKindOf(mark: JsonObject): String? =
        ((mark.fields["layer"] as? JsonObject)?.fields?.get("kind") as? JsonString)?.value

    private fun boundsOf(mark: JsonObject): Bounds {
        val bounds = mark.fields["bounds"] as JsonObject
        val (left, top) = numberOf(bounds, "x") to numberOf(bounds, "y")
        return Bounds(left, top, numberOf(bounds, "width"), numberOf(bounds, "height"))
    }

    private fun numberOf(
        json: JsonObject,
        field: String,
    ): Double = (json.fields[field] as JsonNumber).value

    private fun unionOf(
        first: Bounds,
        second: Bounds,
    ): Bounds {
        val left = min(first.x, second.x)
        val top = min(first.y, second.y)
        val right = max(first.x + first.width, second.x + second.width)
        val bottom = max(first.y + first.height, second.y + second.height)
        return Bounds(left, top, right - left, bottom - top)
    }
}
