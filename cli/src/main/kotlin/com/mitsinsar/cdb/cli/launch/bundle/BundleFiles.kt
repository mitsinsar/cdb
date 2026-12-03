package com.mitsinsar.cdb.cli.launch.bundle

import java.io.IOException
import java.nio.file.Files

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

internal fun readRuntimeRelease(bundle: AppBundle): RuntimeRelease? = bundle.runtimeHome?.let(::readRelease)
