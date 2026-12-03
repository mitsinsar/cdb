package com.mitsinsar.cdb.client.discovery

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test
import java.io.IOException
import java.io.UncheckedIOException
import java.nio.file.Path
import java.util.stream.Stream

private val folder = Path.of("/data/cdb/apps")

class FolderListingTest {
    @Test
    fun `lists the paths in the folder`() {
        val entry = folder.resolve("101.json")

        val listing = listFolder(folder) { Stream.of(entry) }

        assertEquals(FolderListing.Listed(listOf(entry)), listing)
    }

    @Test
    fun `reports the folder unreadable when it cannot be opened`() {
        val listing = listFolder(folder) { throw IOException("Permission denied") }

        assertEquals("Permission denied", (listing as FolderListing.Unreadable).reason)
    }

    @Test
    fun `reports the folder unreadable when reading an entry fails part way`() {
        val failingEntry = UncheckedIOException(IOException("Input/output error"))

        val listing = listFolder(folder) { Stream.of(folder).map<Path> { throw failingEntry } }

        assertEquals("Input/output error", (listing as FolderListing.Unreadable).reason)
    }
}
