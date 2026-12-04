package com.mitsinsar.cdb.agent.tree

import com.mitsinsar.cdb.protocol.response.AgentError
import com.mitsinsar.cdb.protocol.response.NotFoundReason
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

class ElementNotFoundTest {
    private val ordinaryWindow = windowOf()
    private val fileDialog = windowOf().copy(isFileDialog = true)

    @Test
    fun `gives no reason when no searched window is a file dialog`() {
        val error = elementNotFound(listOf("Settings"), listOf(ordinaryWindow))

        assertEquals(AgentError.NotFound(listOf("Settings")), error)
    }

    @Test
    fun `blames the file dialog when it is searched beside its owner`() {
        val error = elementNotFound(listOf("Settings"), listOf(ordinaryWindow, fileDialog))

        assertEquals(NotFoundReason.IN_FILE_DIALOG, error.reason)
    }

    @Test
    fun `blames the file dialog when every searched window is one`() {
        val error = elementNotFound(emptyList(), listOf(fileDialog))

        assertEquals(NotFoundReason.IN_FILE_DIALOG, error.reason)
    }

    @Test
    fun `gives no reason when no window was searched`() {
        val error = elementNotFound(emptyList(), emptyList())

        assertEquals(null, error.reason)
    }
}
