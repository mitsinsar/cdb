package com.mitsinsar.cdb.cli.launch

import java.nio.file.Files
import java.nio.file.Path

private const val INSTALL_LIB_FOLDER = "lib"

internal fun locateInstallFile(
    cliJar: Path,
    folderName: String,
    fileName: String,
): Path? {
    val libFolder = cliJar.parent ?: return null
    if (libFolder.fileName?.toString() != INSTALL_LIB_FOLDER) return null
    val installFolder = libFolder.parent ?: return null
    val file = installFolder.resolve(folderName).resolve(fileName)
    return file.takeIf { path -> Files.isRegularFile(path) }
}
