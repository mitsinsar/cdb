package dev.cdb.agent.discovery

import dev.cdb.protocol.discovery.PortFile
import dev.cdb.protocol.discovery.PortFileCodec
import java.nio.file.Files
import java.nio.file.Path
import java.nio.file.StandardCopyOption
import java.nio.file.attribute.PosixFilePermissions

private const val APPS_DIRECTORY = "apps"
private const val PORT_FILE_EXTENSION = ".json"
private const val TEMPORARY_FILE_EXTENSION = ".tmp"
private const val POSIX_ATTRIBUTE_VIEW = "posix"
private const val SHUTDOWN_THREAD_NAME = "cdb-agent-port-file-cleanup"
private val ownerReadWrite = PosixFilePermissions.fromString("rw-------")

internal class PortFileWriter(
    private val cdbHome: Path,
) {
    fun write(portFile: PortFile): Path {
        val appsDirectory = Files.createDirectories(cdbHome.resolve(APPS_DIRECTORY))
        val target = appsDirectory.resolve("${portFile.pid}$PORT_FILE_EXTENSION")
        val temporary = Files.createTempFile(appsDirectory, "${portFile.pid}-", TEMPORARY_FILE_EXTENSION)
        runCatching { moveIntoPlace(temporary, target, PortFileCodec.encode(portFile)) }
            .onFailure { Files.deleteIfExists(temporary) }
            .getOrThrow()
        return target
    }

    fun deleteOnExit(portFilePath: Path) {
        val cleanup = Thread({ Files.deleteIfExists(portFilePath) }, SHUTDOWN_THREAD_NAME)
        Runtime.getRuntime().addShutdownHook(cleanup)
    }

    private fun moveIntoPlace(
        temporary: Path,
        target: Path,
        content: String,
    ) {
        restrictToOwner(temporary)
        Files.writeString(temporary, content)
        Files.move(temporary, target, StandardCopyOption.ATOMIC_MOVE)
    }

    private fun restrictToOwner(file: Path) {
        if (POSIX_ATTRIBUTE_VIEW !in file.fileSystem.supportedFileAttributeViews()) return
        Files.setPosixFilePermissions(file, ownerReadWrite)
    }
}
