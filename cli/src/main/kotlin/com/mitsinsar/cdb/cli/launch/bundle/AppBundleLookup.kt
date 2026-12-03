package com.mitsinsar.cdb.cli.launch.bundle

import java.nio.file.Files
import java.nio.file.InvalidPathException
import java.nio.file.Path

private const val CONFIG_SUFFIX = ".cfg"

internal fun findAppBundleAt(word: String): BundleLookup {
    val path = existingPathOf(word) ?: return BundleLookup.NotABundle
    return findAppBundle(path)
}

private fun existingPathOf(word: String): Path? {
    val path =
        try {
            Path.of(word)
        } catch (_: InvalidPathException) {
            return null
        }
    return path.takeIf { candidate -> Files.exists(candidate) }
}

internal fun findAppBundle(path: Path): BundleLookup {
    val start = path.toAbsolutePath().normalize()
    return generateSequence(start) { directory -> directory.parent }
        .mapNotNull { directory -> layoutsAt(directory).firstOrNull() }
        .map(::lookupOf)
        .firstOrNull() ?: BundleLookup.NotABundle
}

private fun lookupOf(layout: BundleLayout): BundleLookup {
    val configFile =
        chooseConfigFile(layout)
            ?: return BundleLookup.Broken(BundleText.noLaunchConfig(layout.root))
    val runtimeHome = layout.runtimeHome.takeIf { home -> Files.isDirectory(home) }
    val bundle = AppBundle(layout.root, layout.name, configFile, layout.launcher, runtimeHome, layout.folders)
    return BundleLookup.Found(bundle)
}

private fun chooseConfigFile(layout: BundleLayout): Path? {
    val configFiles = configFilesIn(layout.configDirectory)
    return configFiles.singleOrNull()
        ?: configFiles.firstOrNull { file -> file.fileName.toString() == layout.name + CONFIG_SUFFIX }
}

private fun configFilesIn(directory: Path): List<Path> {
    if (!Files.isDirectory(directory)) return emptyList()
    return Files.list(directory).use { entries ->
        entries.filter { entry -> entry.fileName.toString().endsWith(CONFIG_SUFFIX) }.sorted().toList()
    }
}
