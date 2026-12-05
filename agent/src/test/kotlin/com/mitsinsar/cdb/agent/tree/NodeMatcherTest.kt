package com.mitsinsar.cdb.agent.tree

import com.mitsinsar.cdb.protocol.request.PatternTooExpensiveException
import com.mitsinsar.cdb.protocol.request.TapTarget
import com.mitsinsar.cdb.protocol.request.TextMatch
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertThrows
import org.junit.jupiter.api.Test

private const val COSTLY_NAME_LENGTH = 12
private const val MANY_NAMES = 1_000

class NodeMatcherTest {
    private val windows =
        listOf(
            windowOf(
                namedNode("Settings"),
                namedNode("Set up"),
                namedNode("Increment"),
                namedNode("Logo").copy(testTag = "logo"),
            ),
        )

    @Test
    fun `does not match a substring with exact text`() {
        val matches = findMatches(windows, TapTarget.ByText("Set", TextMatch.EXACT, index = null))

        assertEquals(emptyList<String>(), matches.map { node -> node.name })
    }

    @Test
    fun `matches substrings with contains`() {
        val matches = findMatches(windows, TapTarget.ByText("Set", TextMatch.CONTAINS, index = null))

        assertEquals(listOf("Settings", "Set up"), matches.map { node -> node.name })
    }

    @Test
    fun `matches the whole name exactly`() {
        val matches = findMatches(windows, TapTarget.ByText("Increment", TextMatch.EXACT, index = null))

        assertEquals(listOf("Increment"), matches.map { node -> node.name })
    }

    @Test
    fun `matches by test tag`() {
        val matches = findMatches(windows, TapTarget.ByTag("logo", index = null))

        assertEquals(listOf("Logo"), matches.map { node -> node.name })
    }

    @Test
    fun `does not match an element that is not showing`() {
        val hidden = listOf(windowOf(notShowing(namedNode("Row 36"))))

        val matches = findMatches(hidden, TapTarget.ByText("Row 36", TextMatch.EXACT, index = null))

        assertEquals(emptyList<String>(), matches.map { node -> node.name })
    }

    @Test
    fun `does not match an element under a node that is not showing`() {
        val pane = namedNode(name = null, children = listOf(notShowing(namedNode("Row 36"))), role = "scroll pane")

        val matches = findMatchesUnder(pane, TapTarget.ByText("Row 36", TextMatch.EXACT, index = null))

        assertEquals(emptyList<String>(), matches.map { node -> node.name })
    }

    @Test
    fun `finds nothing for window coordinates`() {
        val matches = findMatches(windows, TapTarget.At(x = 1.0, y = 1.0))

        assertEquals(emptyList<String>(), matches.map { node -> node.name })
    }

    @Test
    fun `matches text and role together`() {
        val saves = listOf(windowOf(namedNode("Save"), namedNode("Save", role = "label")))
        val target = TapTarget.ByText("Save", TextMatch.EXACT, index = null, role = "Push Button")

        val matches = findMatches(saves, target)

        assertEquals(listOf("push button"), matches.map { node -> node.role })
    }

    @Test
    fun `selects by role alone`() {
        val mixed = listOf(windowOf(namedNode("Save"), namedNode("Remember", role = "check box"), namedNode("Name")))

        val matches = findMatches(mixed, TapTarget.ByRole("CHECK BOX", index = null))

        assertEquals(listOf("Remember"), matches.map { node -> node.name })
    }

    @Test
    fun `matches a tag together with a role`() {
        val tagged =
            listOf(windowOf(namedNode("A").copy(testTag = "x"), namedNode("B", role = "label").copy(testTag = "x")))

        val matches = findMatches(tagged, TapTarget.ByTag("x", index = null, role = "label"))

        assertEquals(listOf("B"), matches.map { node -> node.name })
    }

    @Test
    fun `finds a regex anywhere in the name`() {
        val rows = listOf(windowOf(namedNode("Row 12"), namedNode("My Row 3"), namedNode("Row")))

        val matches = findMatches(rows, TapTarget.ByText("Row \\d+", TextMatch.REGEX, index = null))

        assertEquals(listOf("Row 12", "My Row 3"), matches.map { node -> node.name })
    }

    @Test
    fun `anchors a regex to the whole name`() {
        val rows = listOf(windowOf(namedNode("Row 1"), namedNode("Row 12"), namedNode("My Row 1")))

        val matches = findMatches(rows, TapTarget.ByText("^Row 1$", TextMatch.REGEX, index = null))

        assertEquals(listOf("Row 1"), matches.map { node -> node.name })
    }

    @Test
    fun `finds nothing for a nameless node with a regex`() {
        val nameless = listOf(windowOf(namedNode(null)))

        val matches = findMatches(nameless, TapTarget.ByText(".*", TextMatch.REGEX, index = null))

        assertEquals(emptyList<String>(), matches.map { node -> node.name })
    }

    @Test
    fun `refuses a regex whose reads across many names exceed one budget for the lookup`() {
        val name = "a".repeat(COSTLY_NAME_LENGTH) + "!"
        val crowded = listOf(windowOf(*Array(MANY_NAMES) { namedNode(name) }))
        val costly = TapTarget.ByText("(.*a){8}b", TextMatch.REGEX, index = null)

        assertThrows(PatternTooExpensiveException::class.java) { findMatches(crowded, costly) }
    }

    @Test
    fun `matches one name a costly regex reads within the budget`() {
        val single = listOf(windowOf(namedNode("a".repeat(COSTLY_NAME_LENGTH) + "!")))

        val matches = findMatches(single, TapTarget.ByText("(.*a){8}b", TextMatch.REGEX, index = null))

        assertEquals(emptyList<String>(), matches.map { node -> node.name })
    }

    @Test
    fun `matches the first segment of a merged name`() {
        val merged = listOf(windowOf(namedNode("Save, Ctrl+S"), namedNode("Open")))

        val matches = findMatches(merged, TapTarget.ByText("Save", TextMatch.EXACT, index = null))

        assertEquals(listOf("Save, Ctrl+S"), matches.map { node -> node.name })
    }

    @Test
    fun `does not match a first segment shared by two elements`() {
        val merged = listOf(windowOf(namedNode("Save, Ctrl+S"), namedNode("Save, all")))

        val matches = findMatches(merged, TapTarget.ByText("Save", TextMatch.EXACT, index = null))

        assertEquals(emptyList<String>(), matches.map { node -> node.name })
    }

    @Test
    fun `prefers an exact match over a first segment`() {
        val merged = listOf(windowOf(namedNode("Save, Ctrl+S"), namedNode("Save")))

        val matches = findMatches(merged, TapTarget.ByText("Save", TextMatch.EXACT, index = null))

        assertEquals(listOf("Save"), matches.map { node -> node.name })
    }

    @Test
    fun `does not match a first segment for contains or regex`() {
        val merged = listOf(windowOf(namedNode("Save, Ctrl+S")))

        val regex = findMatches(merged, TapTarget.ByText("^Save$", TextMatch.REGEX, index = null))

        assertEquals(emptyList<String>(), regex.map { node -> node.name })
    }

    @Test
    fun `does not match a first segment that is only part of the first segment`() {
        val merged = listOf(windowOf(namedNode("Saved, today")))

        val matches = findMatches(merged, TapTarget.ByText("Save", TextMatch.EXACT, index = null))

        assertEquals(emptyList<String>(), matches.map { node -> node.name })
    }
}
