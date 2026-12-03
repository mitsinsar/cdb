package com.mitsinsar.cdb.cli.launch.bundle

private const val APPLICATION_SECTION = "[Application]"
private const val JAVA_OPTIONS_SECTION = "[JavaOptions]"
private const val ARG_OPTIONS_SECTION = "[ArgOptions]"
private const val CLASSPATH_KEY = "app.classpath"
private const val MAIN_CLASS_KEY = "app.mainclass"
private const val MAIN_MODULE_KEY = "app.mainmodule"
private const val JAVA_OPTION_KEY = "java-options"
private const val ARGUMENT_KEY = "arguments"
private const val WINDOWS_ENTRY_SEPARATOR = ';'
private const val UNIX_ENTRY_SEPARATOR = ':'
private val WINDOWS_DRIVE_PATH = Regex("^[A-Za-z]:[\\\\/].*")

internal data class LaunchConfig(
    val classpath: List<String>,
    val mainClass: String,
    val javaOptions: List<String>,
    val arguments: List<String>,
)

internal sealed interface LaunchConfigParse {
    data class Parsed(
        val config: LaunchConfig,
    ) : LaunchConfigParse

    data class Invalid(
        val problem: String,
    ) : LaunchConfigParse
}

private data class ConfigEntry(
    val section: String,
    val key: String,
    val value: String,
)

internal fun parseLaunchConfig(text: String): LaunchConfigParse {
    val entries = readEntries(text)
    if (entries.any { entry -> entry.section == APPLICATION_SECTION && entry.key == MAIN_MODULE_KEY }) {
        return LaunchConfigParse.Invalid(BundleText.MODULAR_APP)
    }
    val mainClass =
        valuesOf(entries, APPLICATION_SECTION, MAIN_CLASS_KEY).firstOrNull()
            ?: return LaunchConfigParse.Invalid(BundleText.NO_MAIN_CLASS)
    val config =
        LaunchConfig(
            classpath = valuesOf(entries, APPLICATION_SECTION, CLASSPATH_KEY).flatMap(::splitClasspathLine),
            mainClass = mainClass,
            javaOptions = valuesOf(entries, JAVA_OPTIONS_SECTION, JAVA_OPTION_KEY),
            arguments = valuesOf(entries, ARG_OPTIONS_SECTION, ARGUMENT_KEY),
        )
    return LaunchConfigParse.Parsed(config)
}

private fun valuesOf(
    entries: List<ConfigEntry>,
    section: String,
    key: String,
): List<String> =
    entries
        .filter { entry -> entry.section == section && entry.key == key }
        .map { entry -> entry.value }

private fun readEntries(text: String): List<ConfigEntry> {
    var section = ""
    val entries = mutableListOf<ConfigEntry>()
    for (line in text.lines().map { line -> line.trimEnd('\r') }) {
        if (line.startsWith("[") && line.endsWith("]")) {
            section = line
            continue
        }
        val separator = line.indexOf('=')
        if (separator > 0) {
            entries += ConfigEntry(section, line.substring(0, separator).trim(), line.substring(separator + 1))
        }
    }
    return entries
}

private fun splitClasspathLine(line: String): List<String> {
    val separator =
        when {
            line.contains(WINDOWS_ENTRY_SEPARATOR) -> WINDOWS_ENTRY_SEPARATOR
            WINDOWS_DRIVE_PATH.matches(line) -> return listOf(line)
            else -> UNIX_ENTRY_SEPARATOR
        }
    return line.split(separator).filter { entry -> entry.isNotEmpty() }
}
