package dev.cdb.agent.process

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Test
import java.net.URL

private const val COMPOSE = "ui-desktop"

class JarVersionTest {
    @Test
    fun `reads the version from a plain jar name`() {
        assertEquals("1.12.2", versionInJarName(COMPOSE, "ui-desktop-1.12.2.jar"))
    }

    @Test
    fun `reads a pre-release version`() {
        assertEquals("1.8.0-alpha01", versionInJarName(COMPOSE, "ui-desktop-1.8.0-alpha01.jar"))
    }

    @Test
    fun `ignores a packaging suffix after the version`() {
        assertEquals("1.5.12", versionInJarName(COMPOSE, "ui-desktop-1.5.12-7f3a9c2e1b.jar"))
    }

    @Test
    fun `reads nothing from another artifact with the same start`() {
        assertNull(versionInJarName(COMPOSE, "ui-desktop-tooling-1.0.jar"))
    }

    @Test
    fun `reads nothing from a fat jar`() {
        assertNull(versionInJarName(COMPOSE, "MyApp-1.0.0.jar"))
    }

    @Test
    fun `takes the file name from a jar url with an escaped space`() {
        val resource =
            URL("jar:file:/Users/me/My%20App/lib/ui-desktop-1.12.2.jar!/androidx/compose/ui/awt/ComposeWindow.class")

        assertEquals("ui-desktop-1.12.2.jar", jarFileNameOf(resource))
    }

    @Test
    fun `takes no name from a directory or jrt url`() {
        assertNull(jarFileNameOf(URL("file:/Users/me/app/classes/androidx/compose/ui/awt/ComposeWindow.class")))
        assertNull(jarFileNameOf(URL("jrt:/java.desktop/java/awt/Window.class")))
    }
}
