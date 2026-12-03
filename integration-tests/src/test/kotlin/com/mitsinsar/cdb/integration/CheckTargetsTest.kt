@file:OptIn(InternalCdbApi::class)

package com.mitsinsar.cdb.integration

import com.mitsinsar.cdb.client.InternalCdbApi
import com.mitsinsar.cdb.client.connection.ClientResult
import com.mitsinsar.cdb.protocol.request.Command
import com.mitsinsar.cdb.protocol.request.TapTarget
import com.mitsinsar.cdb.protocol.response.CommandResult
import com.mitsinsar.cdb.protocol.response.Response
import com.mitsinsar.cdb.protocol.tree.Bounds
import com.mitsinsar.cdb.protocol.tree.NodeState
import com.mitsinsar.cdb.protocol.tree.UiNode
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.io.TempDir
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.MethodSource
import java.nio.file.Path

private const val CHECK_BOX_ROLE = "check box"
private const val SEARCH_TEXT = "Search"
private const val ROOT_PANE_ROLE = "root pane"
private const val RED_SQUARE_OFFSET_X = 400.0
private const val RED_SQUARE_OFFSET_Y = 250.0
private const val RED_SQUARE_SIZE = 100.0
private val checkTexts = listOf(REMEMBER_TEXT, LOCKED_TEXT, PICKED_TEXT, COPY_LINK_TEXT)

class CheckTargetsTest {
    @ParameterizedTest
    @MethodSource(SAMPLE_APPS_SOURCE)
    fun `shows every check target`(
        sample: SampleAppBuild,
        @TempDir cdbHome: Path,
    ) {
        val nodes =
            SampleAppProcess.start(sample, cdbHome).use { app ->
                awaitNamedNode(app, COPY_LINK_TEXT)
                dumpNodes(app)
            }

        val names = nodes.mapNotNull { node -> node.name }
        assertTrue(names.containsAll(checkTexts), "Names in the dump: $names")
    }

    @ParameterizedTest
    @MethodSource(SAMPLE_APPS_SOURCE)
    fun `keeps the check targets off the red square and the search field`(
        sample: SampleAppBuild,
        @TempDir cdbHome: Path,
    ) {
        val nodes =
            SampleAppProcess.start(sample, cdbHome).use { app ->
                awaitNamedNode(app, COPY_LINK_TEXT)
                dumpNodes(app)
            }

        val searchField = checkNotNull(nodes.firstOrNull { node -> node.name == SEARCH_TEXT }) { "No search field" }
        val redSquare = redSquareIn(nodes)
        val checkNodes = nodes.filter { node -> isCheckNode(node) }
        val overlapping =
            checkNodes.filter { node ->
                overlaps(node.bounds, redSquare) || overlaps(node.bounds, searchField.bounds)
            }
        assertTrue(checkNodes.isNotEmpty(), "No check nodes in the dump")
        assertEquals(emptyList<UiNode>(), overlapping, "Check nodes covering other targets")
    }

    @ParameterizedTest
    @MethodSource(SAMPLE_APPS_SOURCE)
    fun `reports the check box, disabled and selected states`(
        sample: SampleAppBuild,
        @TempDir cdbHome: Path,
    ) {
        SampleAppProcess.start(sample, cdbHome).use { app ->
            awaitNamedNode(app, COPY_LINK_TEXT)
            val before = dumpNodes(app)
            val remember = taggedNode(before, REMEMBER_TAG)
            assertEquals(CHECK_BOX_ROLE, remember.role)
            assertFalse(remember.states.contains(NodeState.CHECKED), "Unchecked at start: ${remember.states}")
            assertFalse(namedNode(before, LOCKED_TEXT).states.contains(NodeState.ENABLED), "Locked is enabled")
            assertTrue(taggedNode(before, PICKED_TAG).states.contains(NodeState.SELECTED), "Picked is not selected")

            assertTapped(app.client.send(Command.Tap(TapTarget.ByTag(REMEMBER_TAG, index = null), window = null)))

            val isChecked = awaitCondition(DROPPED_TIMEOUT_MS) { isChecked(dumpNodes(app)) }
            assertTrue(isChecked, "The remember node never became CHECKED")
        }
    }

    private fun isCheckNode(node: UiNode): Boolean =
        node.name in checkTexts || node.testTag == REMEMBER_TAG || node.testTag == PICKED_TAG

    private fun redSquareIn(nodes: List<UiNode>): Bounds {
        val content = checkNotNull(nodes.firstOrNull { node -> node.role == ROOT_PANE_ROLE }) { "No root pane" }
        val origin = content.bounds
        return Bounds(origin.x + RED_SQUARE_OFFSET_X, origin.y + RED_SQUARE_OFFSET_Y, RED_SQUARE_SIZE, RED_SQUARE_SIZE)
    }

    private fun overlaps(
        first: Bounds,
        second: Bounds,
    ): Boolean =
        first.x < second.x + second.width &&
            second.x < first.x + first.width &&
            first.y < second.y + second.height &&
            second.y < first.y + first.height

    private fun isChecked(nodes: List<UiNode>): Boolean =
        taggedNode(nodes, REMEMBER_TAG).states.contains(NodeState.CHECKED)

    private fun taggedNode(
        nodes: List<UiNode>,
        tag: String,
    ): UiNode = checkNotNull(nodes.firstOrNull { node -> node.testTag == tag }) { "No node tagged $tag" }

    private fun namedNode(
        nodes: List<UiNode>,
        name: String,
    ): UiNode = checkNotNull(nodes.firstOrNull { node -> node.name == name }) { "No node named $name" }

    private fun assertTapped(result: ClientResult) {
        val outcome = (result as? ClientResult.Answered)?.outcome
        assertTrue((outcome as? Response.Outcome.Success)?.result is CommandResult.Tapped, "Tap answered $result")
    }
}
