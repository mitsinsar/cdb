package com.mitsinsar.cdb.cli.screenshot

import com.mitsinsar.cdb.cli.discovery.POSIX_ATTRIBUTE_VIEW
import java.nio.file.Files
import java.nio.file.Path
import java.nio.file.StandardCopyOption
import java.util.UUID

private const val TEMPORARY_PREFIX = ".cdb-"
private const val TEMPORARY_SUFFIX = ".tmp"

internal fun temporarySiblingOf(target: Path): Path =
    target.resolveSibling("$TEMPORARY_PREFIX${UUID.randomUUID()}$TEMPORARY_SUFFIX")

internal fun moveOver(
    temporary: Path,
    target: Path,
) {
    copyPermissionsOfExisting(target, temporary)
    Files.move(temporary, target, StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING)
}

private fun copyPermissionsOfExisting(
    original: Path,
    copy: Path,
) {
    if (!Files.exists(original)) return
    if (POSIX_ATTRIBUTE_VIEW !in original.fileSystem.supportedFileAttributeViews()) return
    Files.setPosixFilePermissions(copy, Files.getPosixFilePermissions(original))
}
