package dev.cdb.integration

import dev.cdb.cli.client.ClientResult
import dev.cdb.protocol.request.Command
import dev.cdb.protocol.response.CommandResult
import dev.cdb.protocol.response.Response
import dev.cdb.protocol.tree.UiNode
import dev.cdb.protocol.tree.WindowTree
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.io.TempDir
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.MethodSource
import java.nio.file.Path
import java.util.concurrent.TimeUnit

private const val SAMPLE_WINDOW_WIDTH = 600.0
private const val SAMPLE_WINDOW_HEIGHT = 400.0
private const val PREFILLED_PASSWORD = "hunter2"
private const val HIDDEN_PROPERTY = "cdb.sample.hidden"
private const val COMPOSED_CONTENT_NAME = "Count: 0"
private const val POLL_INTERVAL_MS = 50L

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
    fun `returns no windows when none is showing`(
        sample: SampleAppBuild,
        @TempDir cdbHome: Path,
    ) {
        val windows =
            SampleAppProcess.start(sample, cdbHome, mapOf(HIDDEN_PROPERTY to "true")).use { app ->
                dumpWindows(app)
            }

        assertEquals(emptyList<WindowTree>(), windows)
    }

    private fun dumpNodes(
        sample: SampleAppBuild,
        cdbHome: Path,
    ): List<UiNode> = SampleAppProcess.start(sample, cdbHome).use(::awaitComposedNodes)

    private fun awaitComposedNodes(app: SampleAppProcess): List<UiNode> {
        val deadline = System.nanoTime() + TimeUnit.MILLISECONDS.toNanos(STARTUP_TIMEOUT_MS)
        while (System.nanoTime() < deadline) {
            val nodes = dumpWindows(app).flatMap { window -> flatten(window.root) }
            if (nodes.any { node -> node.name == COMPOSED_CONTENT_NAME }) return nodes
            Thread.sleep(POLL_INTERVAL_MS)
        }
        error("The sample window showed no \"$COMPOSED_CONTENT_NAME\" within $STARTUP_TIMEOUT_MS ms")
    }

    private fun dumpWindows(app: SampleAppProcess): List<WindowTree> {
        val result = app.client.send(Command.Dump(window = null))
        val outcome = (result as? ClientResult.Answered)?.outcome
        val tree = (outcome as? Response.Outcome.Success)?.result as? CommandResult.TreeResult
        checkNotNull(tree) { "Expected a tree from dump, got $result" }
        return tree.windows
    }

    private fun flatten(node: UiNode): List<UiNode> = listOf(node) + node.children.flatMap(::flatten)
}
