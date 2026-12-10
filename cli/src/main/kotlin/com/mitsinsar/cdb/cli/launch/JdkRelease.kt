package com.mitsinsar.cdb.cli.launch

import com.mitsinsar.cdb.cli.launch.bundle.pathOfWord
import com.mitsinsar.cdb.cli.launch.bundle.readRelease
import java.io.File
import java.io.IOException
import java.nio.file.Files
import java.nio.file.Path

private const val PATH_VARIABLE = "PATH"
private const val WINDOWS_EXECUTABLE_SUFFIX = ".exe"

internal fun readJdkJavaMajor(
    java: String,
    variables: Map<String, String>,
): Int? {
    val executable = locateJava(java, variables) ?: return null
    val javaHome = realPathOf(executable)?.parent?.parent ?: return null
    return readRelease(javaHome)?.javaMajor
}

private fun locateJava(
    java: String,
    variables: Map<String, String>,
): Path? {
    val path = pathOfWord(java) ?: return null
    if (path.nameCount > 1 || path.isAbsolute) return existingExecutable(path.parent, path.fileName.toString())
    return searchPath(java, variables[PATH_VARIABLE].orEmpty())
}

private fun searchPath(
    java: String,
    searchPath: String,
): Path? =
    searchPath
        .split(File.pathSeparator)
        .filter { folder -> folder.isNotEmpty() }
        .mapNotNull(::pathOfWord)
        .firstNotNullOfOrNull { folder -> existingExecutable(folder, java) }

private fun existingExecutable(
    folder: Path?,
    name: String,
): Path? =
    listOf(name, name + WINDOWS_EXECUTABLE_SUFFIX)
        .map { fileName -> folder?.resolve(fileName) ?: Path.of(fileName) }
        .firstOrNull { candidate -> Files.isRegularFile(candidate) }

private fun realPathOf(path: Path): Path? =
    try {
        path.toRealPath()
    } catch (_: IOException) {
        null
    }
