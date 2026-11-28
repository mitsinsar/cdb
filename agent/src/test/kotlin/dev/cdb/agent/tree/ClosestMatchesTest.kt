package dev.cdb.agent.tree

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
}
