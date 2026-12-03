package com.mitsinsar.cdb.cli.launch.bundle

import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.io.TempDir
import java.nio.file.Files
import java.nio.file.Path
import java.nio.file.attribute.FileTime

private const val NOW_MS = 1_000_000_000L
private const val TWO_MINUTES_MS = 120_000L
private const val FIVE_SECONDS_MS = 5_000L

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
        age(finished)

        removeOtherCopies(current, retention { _ -> false })

        assertFalse(Files.exists(finished))
    }

    @Test
    fun `keeps the copy of a running launch`() {
        val current = copyOfSourceWith("app.jar")
        val running = Files.createDirectories(current.destination.resolveSibling("running"))
        age(running)

        removeOtherCopies(current, retention { folder -> folder == running })

        assertTrue(Files.isDirectory(running))
    }

    @Test
    fun `keeps the copy of the current launch`() {
        val current = copyOfSourceWith("app.jar")
        Files.createDirectories(current.destination)
        age(current.destination)

        removeOtherCopies(current, retention { _ -> false })

        assertTrue(Files.isDirectory(current.destination))
    }

    @Test
    fun `leaves other files in the copies folder alone`() {
        val current = copyOfSourceWith("app.jar")
        val stray = Files.createFile(Files.createDirectories(current.destination.parent).resolve("notes.txt"))

        removeOtherCopies(current, retention { _ -> false })

        assertTrue(Files.exists(stray))
    }

    @Test
    fun `keeps a copy made in the last minute even when no app uses it`() {
        val current = copyOfSourceWith("app.jar")
        val fresh = Files.createDirectories(current.destination.resolveSibling("fresh"))
        Files.setLastModifiedTime(fresh, FileTime.fromMillis(NOW_MS - FIVE_SECONDS_MS))

        removeOtherCopies(current, retention { _ -> false })

        assertTrue(Files.isDirectory(fresh))
    }

    @Test
    fun `skips a copy another launch removed while pruning`() {
        val current = copyOfSourceWith("app.jar")
        val copies = listOf("first", "second").map { name -> current.destination.resolveSibling(name) }
        copies.forEach { copy -> age(Files.createDirectories(copy)) }
        val isInUseAfterRemovingTheOthers = { checked: Path ->
            copies.filter { copy -> copy != checked }.forEach(::deleteFolder)
            false
        }

        removeOtherCopies(current, retention(isInUseAfterRemovingTheOthers))

        assertTrue(copies.none(Files::exists))
    }

    private fun retention(isInUse: (Path) -> Boolean): CopyRetention = CopyRetention(isInUse, NOW_MS)

    private fun age(folder: Path) {
        Files.setLastModifiedTime(folder, FileTime.fromMillis(NOW_MS - TWO_MINUTES_MS))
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
