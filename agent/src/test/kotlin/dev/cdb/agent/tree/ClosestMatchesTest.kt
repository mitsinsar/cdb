package dev.cdb.agent.tree

import dev.cdb.protocol.request.WindowSelector
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

class ClosestMatchesTest {
    @Test
    fun `ranks closest names by edit distance`() {
        val windows = listOf(windowOf(namedNode("Increment"), namedNode("Settings"), namedNode("Search")))

        val closest = closestMatches(windows, "Setings")

        assertEquals("Settings", closest.first())
    }

    @Test
    fun `returns no closest matches for an empty tree`() {
        val closest = closestMatches(emptyList(), "Setings")

        assertEquals(emptyList<String>(), closest)
    }

    @Test
    fun `ignores case when ranking`() {
        val closest = rankClosest(listOf("Search", "SETTINGS"), "settings", limit = 1)

        assertEquals(listOf("SETTINGS"), closest)
    }

    @Test
    fun `breaks distance ties alphabetically`() {
        val closest = rankClosest(listOf("cat", "bat", "hat"), "rat", limit = 3)

        assertEquals(listOf("bat", "cat", "hat"), closest)
    }

    @Test
    fun `lists each name once up to the limit`() {
        val closest = rankClosest(listOf("Save", "Save", "Same", "Sale"), "Save", limit = 2)

        assertEquals(listOf("Save", "Sale"), closest)
    }

    @Test
    fun `leaves out nodes without a name`() {
        val windows = listOf(windowOf(namedNode(null), namedNode("Increment")))

        val closest = closestMatches(windows, "Incremnt")

        assertEquals(listOf("Increment"), closest)
    }

    @Test
    fun `ranks window titles against a title selector up to the limit`() {
        val titles = listOf("Preferences", "cdb sample", "cdb samples", "About", "cdb")

        val closest = closestWindowTitles(titles, WindowSelector.ByTitle("cdb sampel"))

        assertEquals(listOf("cdb sample", "cdb samples", "cdb"), closest)
    }

    @Test
    fun `lists every window title for an index selector`() {
        val titles = listOf("Preferences", "cdb sample", "cdb samples", "About")

        val closest = closestWindowTitles(titles, WindowSelector.ByIndex(7))

        assertEquals(titles, closest)
    }

    @Test
    fun `lists every window title when there is no selector`() {
        val titles = listOf("Preferences", "cdb sample", "cdb samples", "About")

        val closest = closestWindowTitles(titles, selector = null)

        assertEquals(titles, closest)
    }
}
