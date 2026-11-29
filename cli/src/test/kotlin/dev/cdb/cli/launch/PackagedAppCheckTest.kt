package dev.cdb.cli.launch

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import java.nio.file.Path

class PackagedAppCheckTest {
    @Test
    fun `refuses a mac app bundle naming java instrument`() {
        val problem = packagedAppProblem(LaunchTarget.Command(listOf("/Applications/MyApp.app")))

        assertTrue(problem!!.contains("java.instrument"))
    }

    @Test
    fun `refuses the launcher inside a mac app bundle`() {
        val target = LaunchTarget.Command(listOf("/Applications/MyApp.app/Contents/MacOS/MyApp"))

        assertEquals(LaunchText.packagedApp("/Applications/MyApp.app/Contents/MacOS/MyApp"), packagedAppProblem(target))
    }

    @Test
    fun `refuses an exe and an msi`() {
        assertTrue(packagedAppProblem(LaunchTarget.Command(listOf("C:\\Apps\\MyApp.exe"))) != null)
        assertTrue(packagedAppProblem(LaunchTarget.Command(listOf("setup.msi"))) != null)
    }

    @Test
    fun `accepts a java exe command`() {
        assertNull(packagedAppProblem(LaunchTarget.Command(listOf("C:\\jdk\\bin\\java.exe", "-jar", "app.jar"))))
    }

    @Test
    fun `accepts a start script and a jar`() {
        assertNull(packagedAppProblem(LaunchTarget.Command(listOf("./build/install/MyApp/bin/MyApp"))))
        assertNull(packagedAppProblem(LaunchTarget.Jar(Path.of("MyApp.jar"), emptyList())))
    }

    @Test
    fun `accepts a main class`() {
        assertNull(packagedAppProblem(LaunchTarget.MainClass("lib/*", "com.example.MainKt", emptyList())))
    }
}
