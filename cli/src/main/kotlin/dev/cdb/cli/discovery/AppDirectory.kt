package dev.cdb.cli.discovery

import dev.cdb.cli.DiscoveryText
import dev.cdb.protocol.DecodeResult
import dev.cdb.protocol.discovery.PortFile
import dev.cdb.protocol.discovery.PortFileCodec
import dev.cdb.protocol.discovery.PortFileLocation
import java.nio.file.Files
import java.nio.file.Path

/** Thrown by [AppDirectory.readLiveApps] when the apps folder exists but cannot be listed. */
class AppDirectoryException(
    override val message: String,
    cause: Throwable,
) : RuntimeException(message, cause)

class AppDirectory(
    val home: Path,
    private val isAlive: (Long) -> Boolean,
) {
    private val appsDirectory: Path = PortFileLocation.appsDirectory(home)

    fun readLiveApps(): List<PortFile> {
        val (live, gone) = readPortFiles().partition { portFile -> isAlive(portFile.pid) }
        gone.forEach(::removeStale)
        return live.sortedBy { portFile -> portFile.pid }
    }

    fun removeStale(portFile: PortFile) {
        // A file that cannot be deleted now is retried by the next run, so it is not worth failing this one.
        runCatching { Files.deleteIfExists(pathOf(portFile)) }
    }

    private fun pathOf(portFile: PortFile): Path = PortFileLocation.pathFor(home, portFile.pid)

    private fun readPortFiles(): List<PortFile> {
        if (!Files.isDirectory(appsDirectory)) return emptyList()
        return listPaths().filter(PortFileLocation::isPortFile).mapNotNull(::readPortFile)
    }

    private fun listPaths(): List<Path> =
        when (val listing = listFolder(appsDirectory, Files::list)) {
            is FolderListing.Listed -> listing.paths
            is FolderListing.Unreadable -> throw unreadable(listing)
        }

    private fun unreadable(listing: FolderListing.Unreadable): AppDirectoryException =
        AppDirectoryException(DiscoveryText.cdbHomeUnreadable(home, listing.reason), listing.error)

    private fun readPortFile(path: Path): PortFile? {
        val text = readText(path) ?: return null
        return (PortFileCodec.decode(text) as? DecodeResult.Decoded)?.value
    }

    private fun readText(path: Path): String? = runCatching { Files.readString(path) }.getOrNull()
}
