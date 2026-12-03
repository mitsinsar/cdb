package com.mitsinsar.cdb.cli.launch.bundle

import java.nio.file.Path

private const val APP_DIRECTORY_VARIABLE = "\$APPDIR"
private const val ROOT_DIRECTORY_VARIABLE = "\$ROOTDIR"
private const val BIN_DIRECTORY_VARIABLE = "\$BINDIR"

internal data class BundleFolders(
    val appDirectory: Path,
    val rootDirectory: Path,
    val binDirectory: Path,
)

internal fun withFoldersReplaced(
    config: LaunchConfig,
    folders: BundleFolders,
): LaunchConfig =
    config.copy(
        classpath = config.classpath.map { value -> replaceFolders(value, folders) },
        javaOptions = config.javaOptions.map { value -> replaceFolders(value, folders) },
        arguments = config.arguments.map { value -> replaceFolders(value, folders) },
    )

private fun replaceFolders(
    value: String,
    folders: BundleFolders,
): String =
    value
        .replace(APP_DIRECTORY_VARIABLE, folders.appDirectory.toString())
        .replace(ROOT_DIRECTORY_VARIABLE, folders.rootDirectory.toString())
        .replace(BIN_DIRECTORY_VARIABLE, folders.binDirectory.toString())
