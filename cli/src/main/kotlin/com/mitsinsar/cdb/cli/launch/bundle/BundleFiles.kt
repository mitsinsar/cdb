package com.mitsinsar.cdb.cli.launch.bundle

import java.io.IOException
import java.nio.file.Files

private const val RELEASE_FILE_NAME = "release"

internal fun readLaunchConfig(bundle: AppBundle): LaunchConfigParse {
    val text =
        try {
            Files.readString(bundle.configFile)
        } catch (error: IOException) {
            return LaunchConfigParse.Invalid(BundleText.unreadableConfig(bundle.configFile, error.toString()))
        }
    return when (val parsed = parseLaunchConfig(text)) {
        is LaunchConfigParse.Parsed -> {
            LaunchConfigParse.Parsed(withFoldersReplaced(parsed.config, bundle.folders))
        }

        is LaunchConfigParse.Invalid -> {
            LaunchConfigParse.Invalid(
                BundleText.invalidConfig(bundle.configFile, parsed.problem),
            )
        }
    }
}

internal fun readRuntimeRelease(bundle: AppBundle): RuntimeRelease? {
    val release = bundle.runtimeHome?.resolve(RELEASE_FILE_NAME) ?: return null
    if (!Files.isRegularFile(release)) return null
    return try {
        parseRuntimeRelease(Files.readString(release))
    } catch (_: IOException) {
        null
    }
}
