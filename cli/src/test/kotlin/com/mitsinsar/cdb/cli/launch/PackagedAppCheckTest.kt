package com.mitsinsar.cdb.cli.launch

import com.mitsinsar.cdb.cli.launch.bundle.BundleText
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.io.TempDir
import java.nio.file.Files
import java.nio.file.Path

class PackagedAppCheckTest {
    @Test
    fun `refuses an installer with the install-first message`() {
        val installers = listOf("MyApp.dmg", "MyApp.pkg", "setup.msi", "MyApp.deb", "MyApp.rpm", "C:\\Apps\\Setup.EXE")

        installers.forEach { path ->
            assertEquals(BundleText.installer(path), packagedAppProblem(LaunchTarget.Command(listOf(path))))
        }
        assertTrue(BundleText.installer("x").contains("Install the app"))
    }

    @Test
    fun `no longer refuses an app bundle path`() {
        assertNull(packagedAppProblem(LaunchTarget.Command(listOf("/Applications/MyApp.app"))))
        assertNull(packagedAppProblem(LaunchTarget.Command(listOf("/Applications/MyApp.app/Contents/MacOS/MyApp"))))
    }

    @Test
    fun `accepts an exe inside a windows app folder`(
        @TempDir temp: Path,
    ) {
        val exe = Files.createFile(Files.createDirectories(temp.resolve("MyApp")).resolve("MyApp.exe"))
        Files.createDirectories(temp.resolve("MyApp/app"))
        Files.createFile(temp.resolve("MyApp/app/MyApp.cfg"))

        assertNull(packagedAppProblem(LaunchTarget.Command(listOf(exe.toString()))))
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
