package dev.cdb.cli.launchrecord

import dev.cdb.cli.discovery.FolderListing
import dev.cdb.cli.discovery.createOwnerOnlyFile
import dev.cdb.cli.discovery.listFolder
import dev.cdb.protocol.DecodeResult
import java.io.IOException
import java.nio.file.Files
import java.nio.file.Path
import java.nio.file.StandardOpenOption

private const val LAUNCHES_FOLDER = "launches"
private const val RECORD_EXTENSION = ".json"

internal fun launchRecordPath(
    cdbHome: Path,
    launchId: String,
): Path = cdbHome.resolve(LAUNCHES_FOLDER).resolve("$launchId$RECORD_EXTENSION")

internal class LaunchRecordStore(
    private val cdbHome: Path,
    private val warn: (String) -> Unit,
) {
    fun write(record: LaunchRecord) {
        val path = pathOf(record.launchId)
        Files.createDirectories(path.toAbsolutePath().parent)
        createOwnerOnlyFile(path)
        Files.writeString(path, LaunchRecordCodec.encode(record), StandardOpenOption.TRUNCATE_EXISTING)
    }

    fun read(launchId: String): LaunchRecord? {
        val path = pathOf(launchId)
        if (!Files.exists(path)) return null
        return load(path)
    }

    fun list(): List<LaunchRecord> {
        val folder = cdbHome.resolve(LAUNCHES_FOLDER)
        if (!Files.isDirectory(folder)) return emptyList()
        return newestFirst(recordFilesIn(folder).mapNotNull(::load))
    }

    fun delete(launchId: String) {
        Files.deleteIfExists(pathOf(launchId))
    }

    fun pathOf(launchId: String): Path {
        require(isLaunchId(launchId)) { "\"$launchId\" is not a launch id" }
        return launchRecordPath(cdbHome, launchId)
    }

    private fun recordFilesIn(folder: Path): List<Path> =
        when (val listing = listFolder(folder, Files::list)) {
            is FolderListing.Listed -> listing.paths.filter { path -> path.toString().endsWith(RECORD_EXTENSION) }
            is FolderListing.Unreadable -> emptyList<Path>().also { warn(skipped(folder, listing.reason)) }
        }

    private fun load(path: Path): LaunchRecord? {
        val text =
            try {
                Files.readString(path)
            } catch (error: IOException) {
                return null.also { warn(skipped(path, error.message ?: error.javaClass.simpleName)) }
            }
        return when (val decoded = LaunchRecordCodec.decode(text)) {
            is DecodeResult.Decoded -> decoded.value
            is DecodeResult.Rejected -> null.also { warn(skipped(path, decoded.reason)) }
        }
    }

    private fun skipped(
        path: Path,
        reason: String,
    ): String = "Skipped the launch record $path: $reason."
}
