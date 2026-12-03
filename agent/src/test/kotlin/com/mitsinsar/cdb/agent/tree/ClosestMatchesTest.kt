package com.mitsinsar.cdb.agent.tree

import com.mitsinsar.cdb.protocol.request.TapTarget
import com.mitsinsar.cdb.protocol.request.TextMatch
import com.mitsinsar.cdb.protocol.request.WindowSelector
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

class ClosestMatchesTest {
    @Test
    fun `ranks closest names by edit distance`() {
        val windows = listOf(windowOf(namedNode("Increment"), namedNode("Settings"), namedNode("Search")))

        val closest = closestIn(windows, textTarget("Setings"))

        assertEquals("Settings", closest.first())
    }

    @Test
    fun `returns no closest matches for an empty tree`() {
        val closest = closestIn(emptyList(), textTarget("Setings"))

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

        val closest = closestIn(windows, textTarget("Incremnt"))

        assertEquals(listOf("Increment"), closest)
    }

    @Test
    fun `leaves out nodes that are not showing`() {
        val windows = listOf(windowOf(notShowing(namedNode("Increment")), namedNode("Incremental")))

        val closest = closestIn(windows, textTarget("Increment"))

        assertEquals(listOf("Incremental"), closest)
    }

    @Test
    fun `ranks test tags against a tag selector`() {
        val windows = listOf(windowOf(namedNode("Increment").copy(testTag = "increment"), namedNode("logo")))

        val closest = closestIn(windows, TapTarget.ByTag("incremnt", index = null))

        assertEquals(listOf("increment"), closest)
    }

    @Test
    fun `ranks texts seen earlier against a text selector`() {
        val closest = closestTo(setOf("Row 49", "Row 50", "Settings"), textTarget("Row 51"))

        assertEquals(listOf("Row 50", "Row 49", "Settings"), closest)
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

    private fun textTarget(text: String) = TapTarget.ByText(text, TextMatch.EXACT, index = null)

    @Test
    fun `ranks role names as closest for a role selector`() {
        val windows =
            listOf(windowOf(namedNode("A"), namedNode("B", role = "check box"), namedNode("C", role = "label")))

        val closest = closestIn(windows, TapTarget.ByRole("chek box", index = null))

        assertEquals(listOf("check box", "label", "push button"), closest)
    }
}
