package dev.cdb.agent.wait

import androidx.compose.ui.awt.ComposeWindow
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Test

class ComposeRecomposersTest {
    private class AppWindow : ComposeWindow()

    @Test
    fun `finds compose's class loader through a subclass of a compose window`() {
        val loader = composeClassLoaderOf(listOf(Any(), AppWindow()))

        assertEquals(ComposeWindow::class.java.classLoader, loader)
    }

    @Test
    fun `finds no class loader when no window is a compose window`() {
        val loader = composeClassLoaderOf(listOf(Any()))

        assertNull(loader)
    }

    @Test
    fun `reads nothing until a compose window has been seen`() {
        val reading = ComposeRecomposers { null }.read()

        assertNull(reading)
    }
}
