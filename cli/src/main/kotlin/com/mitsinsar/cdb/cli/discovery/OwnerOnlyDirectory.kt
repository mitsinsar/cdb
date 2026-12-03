package com.mitsinsar.cdb.cli.discovery

import java.nio.file.Files
import java.nio.file.Path
import java.nio.file.attribute.PosixFilePermissions

private const val OWNER_ALL = "rwx------"

internal fun createOwnerOnlyDirectories(path: Path) {
    path.toAbsolutePath().parent?.let(Files::createDirectories)
    if (Files.isDirectory(path)) return
    if (!isPosix()) {
        Files.createDirectory(path)
        return
    }
    Files.createDirectory(path, PosixFilePermissions.asFileAttribute(PosixFilePermissions.fromString(OWNER_ALL)))
}
