package com.mitsinsar.cdb.cli.launch.bundle

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import java.nio.file.Path

class LaunchConfigTest {
    private fun parsed(text: String): LaunchConfig {
        val parse = parseLaunchConfig(text)
        assertTrue(parse is LaunchConfigParse.Parsed, "expected a parsed config but got $parse")
        return (parse as LaunchConfigParse.Parsed).config
    }

    @Test
    fun `reads every classpath line and the main class`() {
        val config =
            parsed(
                """
                [Application]
                app.classpath=${'$'}APPDIR/app.jar
                app.mainclass=dev.example.MainKt
                app.classpath=${'$'}APPDIR/kotlin-stdlib.jar
                """.trimIndent(),
            )

        assertEquals(listOf("\$APPDIR/app.jar", "\$APPDIR/kotlin-stdlib.jar"), config.classpath)
        assertEquals("dev.example.MainKt", config.mainClass)
    }

    @Test
    fun `splits a classpath line holding several entries`() {
        val unix = parsed("[Application]\napp.mainclass=A\napp.classpath=/one.jar:/two.jar")
        val windows = parsed("[Application]\napp.mainclass=A\napp.classpath=C:\\one.jar;D:\\two.jar")
        val single = parsed("[Application]\napp.mainclass=A\napp.classpath=C:\\one.jar")

        assertEquals(listOf("/one.jar", "/two.jar"), unix.classpath)
        assertEquals(listOf("C:\\one.jar", "D:\\two.jar"), windows.classpath)
        assertEquals(listOf("C:\\one.jar"), single.classpath)
    }

    @Test
    fun `reads java options and arguments in order`() {
        val config =
            parsed(
                """
                [Application]
                app.mainclass=A
                [JavaOptions]
                java-options=-Xmx1g
                java-options=-Dkey=a=b
                [ArgOptions]
                arguments=--first
                arguments=--second
                """.trimIndent(),
            )

        assertEquals(listOf("-Xmx1g", "-Dkey=a=b"), config.javaOptions)
        assertEquals(listOf("--first", "--second"), config.arguments)
    }

    @Test
    fun `refuses a modular app`() {
        val parse = parseLaunchConfig("[Application]\napp.mainmodule=m/dev.example.Main\napp.mainclass=A")

        assertEquals(LaunchConfigParse.Invalid(BundleText.MODULAR_APP), parse)
    }

    @Test
    fun `refuses a config without a main class`() {
        val parse = parseLaunchConfig("[Application]\napp.classpath=/one.jar")

        assertEquals(LaunchConfigParse.Invalid(BundleText.NO_MAIN_CLASS), parse)
    }

    @Test
    fun `replaces the app, root and bin folder variables`() {
        val config =
            LaunchConfig(
                classpath = listOf("\$APPDIR/a.jar"),
                mainClass = "A",
                javaOptions = listOf("-Dx=\$ROOTDIR/r", "-Dy=\$BINDIR"),
                arguments = listOf("\$APPDIR"),
            )
        val folders = BundleFolders(Path.of("/b/app"), Path.of("/b"), Path.of("/b/bin"))

        val replaced = withFoldersReplaced(config, folders)

        assertEquals(listOf("${folders.appDirectory}/a.jar"), replaced.classpath)
        assertEquals(listOf("-Dx=${folders.rootDirectory}/r", "-Dy=${folders.binDirectory}"), replaced.javaOptions)
        assertEquals(listOf("${folders.appDirectory}"), replaced.arguments)
    }

    @Test
    fun `keeps a path with spaces whole`() {
        val config = parsed("[Application]\napp.mainclass=A\napp.classpath=\$APPDIR/my app.jar")
        val folders = BundleFolders(Path.of("/My App/app"), Path.of("/My App"), Path.of("/My App/bin"))

        assertEquals(listOf("${folders.appDirectory}/my app.jar"), withFoldersReplaced(config, folders).classpath)
    }
}
