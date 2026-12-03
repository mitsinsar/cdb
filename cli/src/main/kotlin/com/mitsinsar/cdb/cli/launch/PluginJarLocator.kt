package com.mitsinsar.cdb.cli.launch

import java.nio.file.Path

private const val INSTALL_PLUGIN_FOLDER = "plugin"
private const val BUNDLED_PLUGIN_NAME = "cdb-gradle-plugin.jar"

internal fun locateBundledPlugin(cliJar: Path): Path? =
    locateInstallFile(cliJar, INSTALL_PLUGIN_FOLDER, BUNDLED_PLUGIN_NAME)
