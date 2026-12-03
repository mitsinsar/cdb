@file:OptIn(InternalCdbApi::class)

package com.mitsinsar.cdb.integration

import com.mitsinsar.cdb.client.InternalCdbApi
import com.mitsinsar.cdb.client.connection.ClientResult
import com.mitsinsar.cdb.protocol.request.Command
import com.mitsinsar.cdb.protocol.request.WindowSelector
import com.mitsinsar.cdb.protocol.response.AgentError
import com.mitsinsar.cdb.protocol.response.CommandResult
import com.mitsinsar.cdb.protocol.response.MissingSubject
import com.mitsinsar.cdb.protocol.response.Response
import com.mitsinsar.cdb.protocol.tree.UiNode
import com.mitsinsar.cdb.protocol.tree.WindowTree
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.io.TempDir
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.MethodSource
import java.nio.file.Path

private const val SAMPLE_WINDOW_WIDTH = 900.0
private const val SAMPLE_WINDOW_HEIGHT = 400.0
private const val PREFILLED_PASSWORD = "hunter2"
private const val PASSWORD_ROLE = "password text"
private const val PASSWORD_FIELD_NAME = "Password"
private const val MASKED_VALUE = "***"
private const val HIDDEN_PROPERTY = "cdb.sample.hidden"
private const val COMPOSED_CONTENT_NAME = "Count: 0"
private const val LOGO_TAG = "logo"
private const val MERGED_BUTTON_NAME = "Save, now"

class DumpTest {
    @ParameterizedTest
    @MethodSource(SAMPLE_APPS_SOURCE)
    fun `names the button the field and the icon button`(
        sample: SampleAppBuild,
        @TempDir cdbHome: Path,
    ) {
        val names = dumpNodes(sample, cdbHome).mapNotNull { node -> node.name }

        assertTrue(names.containsAll(listOf("Increment", "Search", "Settings")), "Names in the dump: $names")
    }

    @ParameterizedTest
    @MethodSource(SAMPLE_APPS_SOURCE)
    fun `joins every text merged into a button in its name`(
        sample: SampleAppBuild,
        @TempDir cdbHome: Path,
    ) {
        val names = dumpNodes(sample, cdbHome).mapNotNull { node -> node.name }

        assertTrue(names.contains(MERGED_BUTTON_NAME), "Names in the dump: $names")
    }

    @ParameterizedTest
    @MethodSource(SAMPLE_APPS_SOURCE)
    fun `reports bounds relative to the window`(
        sample: SampleAppBuild,
        @TempDir cdbHome: Path,
    ) {
        val bounds = dumpNodes(sample, cdbHome).first { node -> node.name == "Increment" }.bounds

        assertTrue(bounds.x >= 0 && bounds.x + bounds.width <= SAMPLE_WINDOW_WIDTH, "Bounds: $bounds")
        assertTrue(bounds.y >= 0 && bounds.y + bounds.height <= SAMPLE_WINDOW_HEIGHT, "Bounds: $bounds")
    }

    @ParameterizedTest
    @MethodSource(SAMPLE_APPS_SOURCE)
    fun `hides the password value`(
        sample: SampleAppBuild,
        @TempDir cdbHome: Path,
    ) {
        val values = dumpNodes(sample, cdbHome).mapNotNull { node -> node.value }

        assertFalse(values.any { value -> value.contains(PREFILLED_PASSWORD) }, "Values in the dump: $values")
    }

    @ParameterizedTest
    @MethodSource(SAMPLE_APPS_SOURCE)
    fun `shows the password field with a masked value`(
        sample: SampleAppBuild,
        @TempDir cdbHome: Path,
    ) {
        val passwordField = dumpNodes(sample, cdbHome).single { node -> node.role == PASSWORD_ROLE }

        assertEquals(PASSWORD_FIELD_NAME, passwordField.name)
        assertEquals(MASKED_VALUE, passwordField.value)
    }

    @ParameterizedTest
    @MethodSource(SAMPLE_APPS_SOURCE)
    fun `returns no windows when none is showing`(
        sample: SampleAppBuild,
        @TempDir cdbHome: Path,
    ) {
        val windows =
            SampleAppProcess.start(sample, cdbHome, SampleAppOptions(mapOf(HIDDEN_PROPERTY to "true"))).use { app ->
                app.awaitReady()
                dumpWindows(app)
            }

        assertEquals(emptyList<WindowTree>(), windows)
    }

    @ParameterizedTest
    @MethodSource(SAMPLE_APPS_SOURCE)
    fun `reports closest window titles when no window matches`(
        sample: SampleAppBuild,
        @TempDir cdbHome: Path,
    ) {
        val result =
            SampleAppProcess.start(sample, cdbHome).use { app ->
                app.awaitReady()
                app.client.send(Command.Dump(WindowSelector.ByTitle(MISSPELLED_WINDOW_TITLE)))
            }

        val windowMiss = AgentError.NotFound(closest = listOf(SAMPLE_WINDOW_TITLE), subject = MissingSubject.WINDOW)
        val notFound = Response.Outcome.Failure(windowMiss)
        assertEquals(ClientResult.Answered(notFound), result)
    }

    @ParameterizedTest
    @MethodSource(SAMPLE_APPS_SOURCE)
    fun `reads the logo test tag`(
        sample: SampleAppBuild,
        @TempDir cdbHome: Path,
    ) {
        val tree = SampleAppProcess.start(sample, cdbHome).use(::awaitComposedTree)

        val tags = nodesOf(tree).mapNotNull { node -> node.testTag }
        assertTrue(tags.contains(LOGO_TAG), "Tags in the dump: $tags")
        assertTrue(tree.hasTestTags, "The dump says test tags are not available")
    }

    private fun dumpNodes(
        sample: SampleAppBuild,
        cdbHome: Path,
    ): List<UiNode> = nodesOf(SampleAppProcess.start(sample, cdbHome).use(::awaitComposedTree))

    private fun awaitComposedTree(app: SampleAppProcess): CommandResult.TreeResult {
        val tree = awaitValue(STARTUP_TIMEOUT_MS) { dumpTree(app).takeIf(::hasComposedContent) }
        return checkNotNull(
            tree,
        ) { "The sample window showed no \"$COMPOSED_CONTENT_NAME\" within $STARTUP_TIMEOUT_MS ms" }
    }

    private fun hasComposedContent(tree: CommandResult.TreeResult): Boolean =
        nodesOf(tree).any { node -> node.name == COMPOSED_CONTENT_NAME }

    private fun nodesOf(tree: CommandResult.TreeResult): List<UiNode> =
        tree.windows.flatMap { window -> flattenNodes(window.root) }

    private fun dumpWindows(app: SampleAppProcess): List<WindowTree> = dumpTree(app).windows

    private fun dumpTree(app: SampleAppProcess): CommandResult.TreeResult {
        val result = app.client.send(Command.Dump(window = null))
        val outcome = (result as? ClientResult.Answered)?.outcome
        val tree = (outcome as? Response.Outcome.Success)?.result as? CommandResult.TreeResult
        return checkNotNull(tree) { "Expected a tree from dump, got $result" }
    }
}
