package com.mitsinsar.cdb.cli.launch.gradle

import com.mitsinsar.cdb.cli.isWindows
import java.nio.file.Files
import java.nio.file.Path

private const val SHELL_WRAPPER_NAME = "gradlew"
private const val BATCH_WRAPPER_NAME = "gradlew.bat"

internal fun findGradleWrapper(
    projectFolder: Path,
    wrapperName: String,
): Path? =
    generateSequence(projectFolder) { folder -> folder.parent }
        .map { folder -> folder.resolve(wrapperName) }
        .firstOrNull(Files::isRegularFile)

internal fun gradleWrapperName(osName: String): String =
    if (isWindows(osName)) BATCH_WRAPPER_NAME else SHELL_WRAPPER_NAME
