package com.mitsinsar.cdb.cli.launch.bundle

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.io.TempDir
import java.nio.file.Files
import java.nio.file.Path

class BundleCopyTest {
    @TempDir
    lateinit var temp: Path

    @Test
    fun `copies the app folder with its files`() {
        val copy = copyOfSourceWith("app.jar", "lib/native.dylib")

        copyAppFolder(copy)

        assertTrue(Files.isRegularFile(copy.destination.resolve("app.jar")))
        assertTrue(Files.isRegularFile(copy.destination.resolve("lib/native.dylib")))
    }

    @Test
    fun `removes copies of launches that are no longer running`() {
        val current = copyOfSourceWith("app.jar")
        val finished = Files.createDirectories(current.destination.resolveSibling("finished"))
        Files.writeString(finished.resolve("app.jar"), "")

        removeOtherCopies(current) { _ -> false }

        assertFalse(Files.exists(finished))
    }

    @Test
    fun `keeps the copy of a running launch`() {
        val current = copyOfSourceWith("app.jar")
        val running = Files.createDirectories(current.destination.resolveSibling("running"))

        removeOtherCopies(current) { folder -> folder == running }

        assertTrue(Files.isDirectory(running))
    }

    @Test
    fun `keeps the copy of the current launch`() {
        val current = copyOfSourceWith("app.jar")
        Files.createDirectories(current.destination)

        removeOtherCopies(current) { _ -> false }

        assertTrue(Files.isDirectory(current.destination))
    }

    @Test
    fun `leaves other files in the copies folder alone`() {
        val current = copyOfSourceWith("app.jar")
        val stray = Files.createFile(Files.createDirectories(current.destination.parent).resolve("notes.txt"))

        removeOtherCopies(current) { _ -> false }

        assertEquals(true, Files.exists(stray))
    }

    private fun copyOfSourceWith(vararg files: String): BundleCopy {
        val source = temp.resolve("source")
        files.forEach { name ->
            Files.createDirectories(source.resolve(name).parent)
            Files.writeString(source.resolve(name), name)
        }
        return BundleCopy(source, temp.resolve("home/copies/current"))
    }
}
