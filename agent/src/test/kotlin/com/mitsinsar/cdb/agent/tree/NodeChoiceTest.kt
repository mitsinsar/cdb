package com.mitsinsar.cdb.agent.tree

import com.mitsinsar.cdb.protocol.response.AgentError
import com.mitsinsar.cdb.protocol.tree.NodeState
import com.mitsinsar.cdb.protocol.tree.UiNode
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

class NodeChoiceTest {
    private val save = namedNode("Save")
    private val saveAs = namedNode("Save as")
    private val rememberMe = toggle(NodeState.CHECKED)
    private val rememberMeLabel = namedNode("Remember me", role = "label")

    @Test
    fun `reports no match when nothing matches`() {
        val choice = chooseNode(emptyList(), index = null)

        assertEquals(NodeChoice.NoMatch, choice)
    }

    @Test
    fun `chooses the only match when no index is given`() {
        val choice = chooseNode(listOf(save), index = null)

        assertEquals(NodeChoice.Chosen(save), choice)
    }

    @Test
    fun `reports ambiguity when several match and no index is given`() {
        val choice = chooseNode(listOf(save, saveAs), index = null)

        assertEquals(NodeChoice.Ambiguous(listOf(save, saveAs)), choice)
    }

    @Test
    fun `chooses the match at the index`() {
        val choice = chooseNode(listOf(save, saveAs), index = 1)

        assertEquals(NodeChoice.Chosen(saveAs), choice)
    }

    @Test
    fun `reports an index out of range when it is past the last match`() {
        val choice = chooseNode(listOf(save, saveAs), index = 2)

        assertEquals(NodeChoice.IndexOutOfRange(index = 2, matchCount = 2), choice)
    }

    @Test
    fun `reports an index out of range when it is negative`() {
        val choice = chooseNode(listOf(save, saveAs), index = -1)

        assertEquals(NodeChoice.IndexOutOfRange(index = -1, matchCount = 2), choice)
    }

    @Test
    fun `words an index out of range with the match count`() {
        val error = outOfRangeError(NodeChoice.IndexOutOfRange(index = 5, matchCount = 2))

        assertEquals(AgentError.BadRequest("Index 5 is out of range; 2 elements match"), error)
    }

    @Test
    fun `chooses the toggle over its label`() {
        val choice = chooseNode(listOf(rememberMeLabel, rememberMe), index = null)

        assertEquals(NodeChoice.Chosen(rememberMe), choice)
    }

    @Test
    fun `stays ambiguous between two toggles`() {
        val other = toggle(NodeState.UNCHECKED)

        val choice = chooseNode(listOf(rememberMe, other), index = null)

        assertEquals(NodeChoice.Ambiguous(listOf(rememberMe, other)), choice)
    }

    @Test
    fun `stays ambiguous between a toggle and a button`() {
        val button = namedNode("Remember me")

        val choice = chooseNode(listOf(rememberMe, button), index = null)

        assertEquals(NodeChoice.Ambiguous(listOf(rememberMe, button)), choice)
    }

    private fun toggle(checkState: NodeState): UiNode =
        namedNode("Remember me", role = "check box").copy(states = setOf(NodeState.ENABLED, checkState))
}
