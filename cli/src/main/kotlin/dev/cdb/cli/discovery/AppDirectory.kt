package dev.cdb.cli.discovery

import dev.cdb.protocol.DecodeResult
import dev.cdb.protocol.discovery.PortFile
import dev.cdb.protocol.discovery.PortFileCodec
import java.nio.file.Files
import java.nio.file.Path

private const val APPS_DIRECTORY = "apps"
private const val PORT_FILE_EXTENSION = ".json"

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
        Files.deleteIfExists(pathOf(portFile))
    }

    private fun pathOf(portFile: PortFile): Path = appsDirectory.resolve("${portFile.pid}$PORT_FILE_EXTENSION")

    private fun readPortFiles(): List<PortFile> {
        if (!Files.isDirectory(appsDirectory)) return emptyList()
        val paths = Files.list(appsDirectory).use { stream -> stream.toList() }
        return paths.filter(::isPortFile).mapNotNull(::readPortFile)
    }

    private fun isPortFile(path: Path): Boolean = path.fileName.toString().endsWith(PORT_FILE_EXTENSION)

    private fun readPortFile(path: Path): PortFile? {
        val text = readText(path) ?: return null
        return (PortFileCodec.decode(text) as? DecodeResult.Decoded)?.value
    }

    private fun readText(path: Path): String? = runCatching { Files.readString(path) }.getOrNull()
}
