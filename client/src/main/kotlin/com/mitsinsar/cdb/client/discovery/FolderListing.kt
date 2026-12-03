package com.mitsinsar.cdb.client.discovery

import com.mitsinsar.cdb.client.InternalCdbApi
import java.io.IOException
import java.io.UncheckedIOException
import java.nio.file.Path
import java.util.stream.Collectors
import java.util.stream.Stream

@InternalCdbApi
sealed interface FolderListing {
    data class Listed(
        val paths: List<Path>,
    ) : FolderListing

    data class Unreadable(
        val reason: String,
        val error: Exception,
    ) : FolderListing
}

@InternalCdbApi
fun listFolder(
    folder: Path,
    openListing: (Path) -> Stream<Path>,
): FolderListing =
    try {
        FolderListing.Listed(openListing(folder).use { stream -> stream.collect(Collectors.toList()) })
    } catch (error: IOException) {
        FolderListing.Unreadable(reasonOf(error), error)
    } catch (error: UncheckedIOException) {
        FolderListing.Unreadable(reasonOf(error.cause ?: error), error)
    }

private fun reasonOf(error: Exception): String = error.message ?: error.javaClass.simpleName
