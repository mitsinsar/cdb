package com.mitsinsar.cdb.cli.launch.bundle

import java.nio.file.Files
import java.nio.file.Path

private const val MAC_APP_SUFFIX = ".app"
private const val WINDOWS_LAUNCHER_SUFFIX = ".exe"

internal data class BundleLayout(
    val root: Path,
    val name: String,
    val launcher: Path,
    val configDirectory: Path,
    val runtimeHome: Path,
    val folders: BundleFolders,
)

internal fun layoutsAt(directory: Path): List<BundleLayout> =
    listOfNotNull(macLayout(directory), linuxLayout(directory), windowsLayout(directory))

private fun macLayout(directory: Path): BundleLayout? {
    val folderName = directory.fileName?.toString() ?: return null
    if (!folderName.endsWith(MAC_APP_SUFFIX, ignoreCase = true)) return null
    val name = folderName.dropLast(MAC_APP_SUFFIX.length)
    val contents = directory.resolve("Contents")
    val launcher = contents.resolve("MacOS").resolve(name)
    if (!Files.isRegularFile(launcher)) return null
    val folders = BundleFolders(contents.resolve("app"), contents, contents.resolve("MacOS"))
    val runtimeHome = contents.resolve("runtime").resolve("Contents").resolve("Home")
    return BundleLayout(directory, name, launcher, folders.appDirectory, runtimeHome, folders)
}

private fun linuxLayout(directory: Path): BundleLayout? {
    val name = directory.fileName?.toString() ?: return null
    val launcher = directory.resolve("bin").resolve(name)
    val appDirectory = directory.resolve("lib").resolve("app")
    if (!Files.isRegularFile(launcher) || !Files.isDirectory(appDirectory)) return null
    val folders = BundleFolders(appDirectory, directory, directory.resolve("bin"))
    return BundleLayout(directory, name, launcher, appDirectory, directory.resolve("lib").resolve("runtime"), folders)
}

private fun windowsLayout(directory: Path): BundleLayout? {
    val name = directory.fileName?.toString() ?: return null
    val launcher = directory.resolve(name + WINDOWS_LAUNCHER_SUFFIX)
    val appDirectory = directory.resolve("app")
    if (!Files.isRegularFile(launcher) || !Files.isDirectory(appDirectory)) return null
    val folders = BundleFolders(appDirectory, directory, directory)
    return BundleLayout(directory, name, launcher, appDirectory, directory.resolve("runtime"), folders)
}
