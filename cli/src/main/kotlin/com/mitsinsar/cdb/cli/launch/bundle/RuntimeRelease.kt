package com.mitsinsar.cdb.cli.launch.bundle

private const val VERSION_KEY = "JAVA_VERSION"
private const val MODULES_KEY = "MODULES"
private const val OLD_VERSION_PREFIX = "1."
private val LEADING_NUMBER = Regex("^(\\d+)")

internal data class RuntimeRelease(
    val javaMajor: Int?,
    val modules: Set<String>,
)

internal fun parseRuntimeRelease(text: String): RuntimeRelease {
    val values = readReleaseValues(text)
    return RuntimeRelease(
        javaMajor = majorOf(values[VERSION_KEY].orEmpty()),
        modules = modulesOf(values[MODULES_KEY].orEmpty()),
    )
}

private fun readReleaseValues(text: String): Map<String, String> =
    text
        .lines()
        .filter { line -> line.contains('=') }
        .associate { line -> line.substringBefore('=').trim() to line.substringAfter('=').trim().trim('"') }

private fun modulesOf(value: String): Set<String> =
    value
        .split(' ')
        .filter { module -> module.isNotEmpty() }
        .toSet()

private fun majorOf(version: String): Int? {
    val significant = if (version.startsWith(OLD_VERSION_PREFIX)) version.removePrefix(OLD_VERSION_PREFIX) else version
    val digits = LEADING_NUMBER.find(significant) ?: return null
    return digits.groupValues[1].toIntOrNull()
}
