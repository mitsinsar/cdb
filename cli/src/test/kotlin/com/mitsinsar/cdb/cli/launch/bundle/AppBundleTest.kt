package com.mitsinsar.cdb.cli.launch.bundle

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertInstanceOf
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.io.TempDir
import java.nio.file.Files
import java.nio.file.Path

class AppBundleTest {
    @TempDir
    lateinit var temp: Path

    private fun file(path: Path): Path {
        Files.createDirectories(path.parent)
        return Files.writeString(path, "")
    }

    private fun foundBundle(path: Path): AppBundle = (findAppBundle(path) as BundleLookup.Found).bundle

    private fun macBundle(): Path {
        val app = temp.resolve("My App.app")
        file(app.resolve("Contents/MacOS/My App"))
        file(app.resolve("Contents/app/My App.cfg"))
        Files.createDirectories(app.resolve("Contents/runtime/Contents/Home"))
        return app
    }

    @Test
    fun `finds a mac bundle from its folder`() {
        val app = macBundle()

        val bundle = foundBundle(app)

        assertEquals("My App", bundle.name)
        assertEquals(app.resolve("Contents/app/My App.cfg"), bundle.configFile)
        assertEquals(app.resolve("Contents/runtime/Contents/Home"), bundle.runtimeHome)
        assertEquals(
            BundleFolders(app.resolve("Contents/app"), app.resolve("Contents"), app.resolve("Contents/MacOS")),
            bundle.folders,
        )
    }

    @Test
    fun `finds a mac bundle from its launcher path`() {
        val app = macBundle()

        val bundle = foundBundle(app.resolve("Contents/MacOS/My App"))

        assertEquals(app, bundle.root)
        assertEquals(app.resolve("Contents/MacOS/My App"), bundle.launcher)
    }

    @Test
    fun `finds a linux app folder`() {
        val root = temp.resolve("MyApp")
        file(root.resolve("bin/MyApp"))
        file(root.resolve("lib/app/MyApp.cfg"))

        val bundle = foundBundle(root)

        assertEquals(root.resolve("bin/MyApp"), bundle.launcher)
        assertNull(bundle.runtimeHome)
        assertEquals(BundleFolders(root.resolve("lib/app"), root, root.resolve("bin")), bundle.folders)
    }

    @Test
    fun `finds a windows app folder`() {
        val root = temp.resolve("MyApp")
        file(root.resolve("MyApp.exe"))
        file(root.resolve("app/MyApp.cfg"))
        Files.createDirectories(root.resolve("runtime"))

        val bundle = foundBundle(root.resolve("MyApp.exe"))

        assertEquals(root.resolve("runtime"), bundle.runtimeHome)
        assertEquals(BundleFolders(root.resolve("app"), root, root), bundle.folders)
    }

    @Test
    fun `picks the config named after the app when several exist`() {
        val root = temp.resolve("MyApp")
        file(root.resolve("MyApp.exe"))
        file(root.resolve("app/Other.cfg"))
        file(root.resolve("app/MyApp.cfg"))

        assertEquals(root.resolve("app/MyApp.cfg"), foundBundle(root).configFile)
    }

    @Test
    fun `answers not a bundle for an ordinary folder`() {
        file(temp.resolve("plain/readme.txt"))

        assertEquals(BundleLookup.NotABundle, findAppBundle(temp.resolve("plain")))
    }

    @Test
    fun `reports a bundle without a launch config`() {
        val app = temp.resolve("MyApp.app")
        file(app.resolve("Contents/MacOS/MyApp"))

        val lookup = findAppBundle(app)

        val broken = assertInstanceOf(BundleLookup.Broken::class.java, lookup)
        assertEquals(BundleText.noLaunchConfig(app), broken.problem)
    }
}
