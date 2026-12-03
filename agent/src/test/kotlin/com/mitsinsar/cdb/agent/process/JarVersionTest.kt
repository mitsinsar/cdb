package com.mitsinsar.cdb.agent.process

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Test
import java.net.URL

private const val COMPOSE = "ui-desktop"
private const val LIB_DIRECTORY_URL = "jar:file:/Users/me/lib/"
private const val COMPOSE_WINDOW_ENTRY = "!/androidx/compose/ui/awt/ComposeWindow.class"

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
    fun `decodes an escape in the jar's own file name`() {
        val resource = composeWindowIn("ui-desktop-1.2.3-my%20build.jar")

        assertEquals("ui-desktop-1.2.3-my build.jar", jarFileNameOf(resource))
    }

    @Test
    fun `decodes a character written as several escaped bytes`() {
        val resource = composeWindowIn("ui-desktop-1.2.3-caf%C3%A9.jar")

        assertEquals("ui-desktop-1.2.3-caf\u00e9.jar", jarFileNameOf(resource))
    }

    @Test
    fun `keeps a percent sign that starts no escape`() {
        val resource = composeWindowIn("ui-desktop-1.2.3-100%.jar")

        assertEquals("ui-desktop-1.2.3-100%.jar", jarFileNameOf(resource))
    }

    @Test
    fun `takes no name from a directory or jrt url`() {
        assertNull(jarFileNameOf(URL("file:/Users/me/app/classes/androidx/compose/ui/awt/ComposeWindow.class")))
        assertNull(jarFileNameOf(URL("jrt:/java.desktop/java/awt/Window.class")))
    }
}

private fun composeWindowIn(jarName: String): URL = URL("$LIB_DIRECTORY_URL$jarName$COMPOSE_WINDOW_ENTRY")
