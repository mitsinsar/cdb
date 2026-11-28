package dev.cdb.cli.discovery

import dev.cdb.cli.CliText
import dev.cdb.protocol.DecodeResult
import dev.cdb.protocol.discovery.PortFile
import dev.cdb.protocol.discovery.PortFileCodec
import java.io.IOException
import java.nio.file.Files
import java.nio.file.Path

private const val APPS_DIRECTORY = "apps"
private const val PORT_FILE_EXTENSION = ".json"

/** Thrown by [AppDirectory.readLiveApps] when the apps folder exists but cannot be listed. */
class AppDirectoryException(
    override val message: String,
    cause: Throwable,
) : RuntimeException(message, cause)

class AppDirectory(
    val home: Path,
    private val isAlive: (Long) -> Boolean,
) {
    private val appsDirectory: Path = home.resolve(APPS_DIRECTORY)

    fun readLiveApps(): List<PortFile> {
        val (live, gone) = readPortFiles().partition { portFile -> isAlive(portFile.pid) }
        gone.forEach(::removeStale)
        return live.sortedBy { portFile -> portFile.pid }
    }

    fun removeStale(portFile: PortFile) {
        // A file that cannot be deleted now is retried by the next run, so it is not worth failing this one.
        runCatching { Files.deleteIfExists(pathOf(portFile)) }
    }

    private fun pathOf(portFile: PortFile): Path = appsDirectory.resolve("${portFile.pid}$PORT_FILE_EXTENSION")

    private fun readPortFiles(): List<PortFile> {
        if (!Files.isDirectory(appsDirectory)) return emptyList()
        return listPaths().filter(::isPortFile).mapNotNull(::readPortFile)
    }

    private fun listPaths(): List<Path> =
        try {
            Files.list(appsDirectory).use { stream -> stream.toList() }
        } catch (error: IOException) {
            val reason = error.message ?: error.javaClass.simpleName
            throw AppDirectoryException(CliText.cdbHomeUnreadable(home, reason), error)
        }

    private fun isPortFile(path: Path): Boolean = path.fileName.toString().endsWith(PORT_FILE_EXTENSION)

    private fun readPortFile(path: Path): PortFile? {
        val text = readText(path) ?: return null
        return (PortFileCodec.decode(text) as? DecodeResult.Decoded)?.value
    }

    private fun readText(path: Path): String? = runCatching { Files.readString(path) }.getOrNull()
}
