package com.mitsinsar.cdb.cli.launch.bundle

import java.nio.file.Path

internal data class AppBundle(
    val root: Path,
    val name: String,
    val configFile: Path,
    val launcher: Path,
    val runtimeHome: Path?,
    val folders: BundleFolders,
)

internal sealed interface BundleLookup {
    data class Found(
        val bundle: AppBundle,
    ) : BundleLookup

    data object NotABundle : BundleLookup

    data class Broken(
        val problem: String,
    ) : BundleLookup
}
