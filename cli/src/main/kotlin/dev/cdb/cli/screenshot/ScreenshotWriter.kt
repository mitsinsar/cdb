package dev.cdb.cli.screenshot

import java.io.IOException
import java.nio.file.FileSystemException
import java.nio.file.Files
import java.nio.file.Path
import java.nio.file.StandardCopyOption
import java.util.Base64

private const val TEMPORARY_PREFIX = ".cdb-screenshot-"
private const val TEMPORARY_SUFFIX = ".tmp"

internal fun decodePng(pngBase64: String): ByteArray? =
    try {
        Base64.getDecoder().decode(pngBase64)
    } catch (_: IllegalArgumentException) {
        null
    }

internal fun writePng(
    png: ByteArray,
    path: Path,
): PngWrite {
    val absolutePath = absolutePathOf(path)
    return try {
        replaceWith(png, absolutePath)
        PngWrite.Written(absolutePath)
    } catch (error: IOException) {
        PngWrite.Failed(reasonOf(error))
    }
}

private fun replaceWith(
    png: ByteArray,
    target: Path,
) {
    val temporary = Files.createTempFile(target.parent, TEMPORARY_PREFIX, TEMPORARY_SUFFIX)
    try {
        Files.write(temporary, png)
        Files.move(temporary, target, StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING)
    } finally {
        Files.deleteIfExists(temporary)
    }
}

internal fun isInExistingFolder(path: Path): Boolean {
    val folder = folderOf(path) ?: return true
    return Files.isDirectory(folder)
}

internal fun isFolder(path: Path): Boolean = Files.isDirectory(path)

internal fun absolutePathOf(path: Path): Path = path.toAbsolutePath().normalize()

internal fun folderOf(path: Path): Path? = absolutePathOf(path).parent

private fun reasonOf(error: IOException): String =
    when (error) {
        is FileSystemException -> error.reason ?: error.javaClass.simpleName
        else -> error.message ?: error.javaClass.simpleName
    }
