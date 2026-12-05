package com.mitsinsar.cdb.client.discovery

import com.mitsinsar.cdb.client.InternalCdbApi
import com.mitsinsar.cdb.protocol.DecodeResult
import com.mitsinsar.cdb.protocol.discovery.PortFile
import com.mitsinsar.cdb.protocol.discovery.PortFileCodec
import com.mitsinsar.cdb.protocol.discovery.PortFileLocation
import java.nio.file.Files
import java.nio.file.Path

/** Thrown by [AppDirectory.readLiveApps] and [AppDirectory.sweepApps] when the apps folder cannot be listed. */
@InternalCdbApi
class AppDirectoryException(
    override val message: String,
    cause: Throwable,
) : RuntimeException(message, cause)

@InternalCdbApi
class AppDirectory(
    val home: Path,
    private val isAlive: (Long) -> Boolean,
    private val warn: (String) -> Unit,
) {
    private val appsDirectory: Path = PortFileLocation.appsDirectory(home)

    fun readLiveApps(): List<PortFile> = sweepApps().live

    fun sweepApps(): SweptApps {
        val (live, gone) = readPortFiles().partition { portFile -> isAlive(portFile.pid) }
        gone.forEach(::removeStale)
        val removedCount = gone.count { portFile -> !hasPortFile(portFile) }
        return SweptApps(live.sortedBy { portFile -> portFile.pid }, removedCount)
    }

    fun hasPortFile(portFile: PortFile): Boolean = Files.exists(pathOf(portFile))

    fun removeStale(portFile: PortFile) {
        // A file that cannot be deleted now is retried by the next run, so it is not worth failing this one.
        runCatching { Files.deleteIfExists(pathOf(portFile)) }
    }

    private fun pathOf(portFile: PortFile): Path = PortFileLocation.pathFor(home, portFile.pid)

    private fun readPortFiles(): List<PortFile> {
        if (!Files.isDirectory(appsDirectory)) return emptyList()
        val decoded = listPaths().filter(PortFileLocation::isPortFile).associateWith(::decodePortFile)
        decoded.forEach { (path, result) -> warnIfRejected(path, result) }
        return decoded.values.filterIsInstance<DecodeResult.Decoded<PortFile>>().map { result -> result.value }
    }

    private fun listPaths(): List<Path> =
        when (val listing = listFolder(appsDirectory, Files::list)) {
            is FolderListing.Listed -> listing.paths
            is FolderListing.Unreadable -> throw unreadable(listing)
        }

    private fun unreadable(listing: FolderListing.Unreadable): AppDirectoryException =
        AppDirectoryException(DiscoveryText.cdbHomeUnreadable(home, listing.reason), listing.error)

    private fun decodePortFile(path: Path): DecodeResult<PortFile>? {
        val text = runCatching { Files.readString(path) }.getOrNull() ?: return null
        return PortFileCodec.decode(text)
    }

    private fun warnIfRejected(
        path: Path,
        result: DecodeResult<PortFile>?,
    ) {
        if (result is DecodeResult.Rejected) warn(DiscoveryText.undecodablePortFile(path, result.reason))
    }
}
