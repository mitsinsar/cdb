package com.mitsinsar.cdb.agent.tree

import com.mitsinsar.cdb.protocol.response.AgentError
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

class NodeChoiceTest {
    private val save = namedNode("Save")
    private val saveAs = namedNode("Save as")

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
}
