package com.mitsinsar.cdb.cli.launch

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import java.nio.file.Path

class PackagedAppCheckTest {
    @Test
    fun `refuses a mac app bundle naming java instrument`() {
        val problem = packagedAppProblem(LaunchTarget.Command(listOf("/Applications/MyApp.app")))

        assertEquals(LaunchText.packagedApp("/Applications/MyApp.app"), problem)
        assertTrue(LaunchText.packagedApp("x").contains("java.instrument"))
    }

    @Test
    fun `refuses the launcher inside a mac app bundle`() {
        val target = LaunchTarget.Command(listOf("/Applications/MyApp.app/Contents/MacOS/MyApp"))

        assertEquals(LaunchText.packagedApp("/Applications/MyApp.app/Contents/MacOS/MyApp"), packagedAppProblem(target))
    }

    @Test
    fun `refuses an exe and an msi`() {
        assertEquals(
            LaunchText.packagedApp("C:\\Apps\\MyApp.exe"),
            packagedAppProblem(LaunchTarget.Command(listOf("C:\\Apps\\MyApp.exe"))),
        )
        assertEquals(LaunchText.packagedApp("setup.msi"), packagedAppProblem(LaunchTarget.Command(listOf("setup.msi"))))
    }

    @Test
    fun `refuses a mac app launcher whatever its letter case`() {
        val path = "/Applications/MyApp.APP/contents/macos/MyApp"

        assertEquals(LaunchText.packagedApp(path), packagedAppProblem(LaunchTarget.Command(listOf(path))))
    }

    @Test
    fun `accepts a java exe command in any letter case`() {
        assertNull(packagedAppProblem(LaunchTarget.Command(listOf("C:\\jdk\\bin\\JAVA.EXE", "-jar", "app.jar"))))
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
