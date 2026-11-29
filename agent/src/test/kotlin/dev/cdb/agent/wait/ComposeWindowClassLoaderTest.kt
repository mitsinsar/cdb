package dev.cdb.agent.wait

import androidx.compose.ui.awt.ComposePanel
import androidx.compose.ui.awt.ComposeWindow
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Test
import java.awt.Container

class ComposeWindowClassLoaderTest {
    private class AppWindow : ComposeWindow()

    private class AppPanel : ComposePanel()

    @Test
    fun `finds compose's class loader through a subclass of a compose window`() {
        val loader = composeClassLoaderOf(listOf(Container(), AppWindow()))

        assertEquals(ComposeWindow::class.java.classLoader, loader)
    }

    @Test
    fun `finds compose's class loader through a compose panel inside a plain window`() {
        val plainWindow = Container().apply { add(Container().apply { add(AppPanel()) }) }

        val loader = composeClassLoaderOf(listOf(plainWindow))

        assertEquals(ComposePanel::class.java.classLoader, loader)
    }

    @Test
    fun `finds no class loader when no window holds compose`() {
        val loader = composeClassLoaderOf(listOf(Container().apply { add(Container()) }))

        assertNull(loader)
    }
}
