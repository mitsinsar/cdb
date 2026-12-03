package com.mitsinsar.cdb.cli.launch

import com.mitsinsar.cdb.cli.launch.bundle.parseRuntimeRelease
import java.io.File
import java.io.IOException
import java.nio.file.Files
import java.nio.file.InvalidPathException
import java.nio.file.Path

private const val PATH_VARIABLE = "PATH"
private const val RELEASE_FILE_NAME = "release"
private const val WINDOWS_EXECUTABLE_SUFFIX = ".exe"

internal fun readJdkJavaMajor(
    java: String,
    variables: Map<String, String>,
): Int? {
    val executable = locateJava(java, variables) ?: return null
    val release = realPathOf(executable)?.parent?.parent?.resolve(RELEASE_FILE_NAME) ?: return null
    if (!Files.isRegularFile(release)) return null
    return try {
        parseRuntimeRelease(Files.readString(release)).javaMajor
    } catch (_: IOException) {
        null
    }
}

private fun locateJava(
    java: String,
    variables: Map<String, String>,
): Path? {
    val path = pathOf(java) ?: return null
    if (path.nameCount > 1 || path.isAbsolute) return path.takeIf { file -> Files.isRegularFile(file) }
    return searchPath(java, variables[PATH_VARIABLE].orEmpty())
}

private fun searchPath(
    java: String,
    searchPath: String,
): Path? =
    searchPath
        .split(File.pathSeparator)
        .filter { folder -> folder.isNotEmpty() }
        .mapNotNull(::pathOf)
        .flatMap { folder -> listOf(java, java + WINDOWS_EXECUTABLE_SUFFIX).map(folder::resolve) }
        .firstOrNull { candidate -> Files.isRegularFile(candidate) }

private fun pathOf(text: String): Path? =
    try {
        Path.of(text)
    } catch (_: InvalidPathException) {
        null
    }

private fun realPathOf(path: Path): Path? =
    try {
        path.toRealPath()
    } catch (_: IOException) {
        null
    }
