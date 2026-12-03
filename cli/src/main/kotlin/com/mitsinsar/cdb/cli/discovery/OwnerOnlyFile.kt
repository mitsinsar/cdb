package com.mitsinsar.cdb.cli.discovery

import java.nio.file.FileSystems
import java.nio.file.Files
import java.nio.file.Path
import java.nio.file.attribute.PosixFilePermissions

internal const val POSIX_ATTRIBUTE_VIEW = "posix"
private const val OWNER_READ_WRITE = "rw-------"

internal fun createOwnerOnlyFile(path: Path) {
    if (Files.exists(path)) return
    if (!isPosix()) {
        Files.createFile(path)
        return
    }
    Files.createFile(path, PosixFilePermissions.asFileAttribute(PosixFilePermissions.fromString(OWNER_READ_WRITE)))
}

internal fun isPosix(): Boolean = POSIX_ATTRIBUTE_VIEW in FileSystems.getDefault().supportedFileAttributeViews()
