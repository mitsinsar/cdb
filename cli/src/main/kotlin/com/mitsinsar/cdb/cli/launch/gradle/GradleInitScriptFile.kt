package com.mitsinsar.cdb.cli.launch.gradle

import com.mitsinsar.cdb.cli.discovery.createOwnerOnlyFile
import java.nio.file.Files
import java.nio.file.Path

private const val INIT_SCRIPTS_FOLDER = "gradle"
private const val INIT_SCRIPT_EXTENSION = ".gradle"

internal fun gradleInitScriptFile(
    cdbHome: Path,
    launchId: String,
): Path = cdbHome.resolve(INIT_SCRIPTS_FOLDER).resolve("$launchId$INIT_SCRIPT_EXTENSION")

internal fun writeGradleInitScript(
    scriptFile: Path,
    settings: GradleInitSettings,
) {
    scriptFile.toAbsolutePath().parent?.let(Files::createDirectories)
    createOwnerOnlyFile(scriptFile)
    Files.writeString(scriptFile, gradleInitScriptText(settings))
}
