package dev.cdb.integration

private const val SAMPLE_APPS_PROPERTY = "cdb.sampleApps"
private const val ENTRY_SEPARATOR = ","
private const val VERSION_SEPARATOR = "="

const val SAMPLE_APPS_SOURCE = "dev.cdb.integration.SampleAppsKt#availableSampleApps"

data class SampleAppBuild(
    val composeVersion: String,
    val classpath: String,
) {
    override fun toString(): String = "Compose $composeVersion"
}

fun availableSampleApps(): List<SampleAppBuild> {
    val entries =
        checkNotNull(System.getProperty(SAMPLE_APPS_PROPERTY)) { "System property $SAMPLE_APPS_PROPERTY is not set" }
    return entries.split(ENTRY_SEPARATOR).map(::parseSampleApp)
}

private fun parseSampleApp(entry: String): SampleAppBuild {
    val composeVersion = entry.substringBefore(VERSION_SEPARATOR)
    val classpath = entry.substringAfter(VERSION_SEPARATOR, missingDelimiterValue = "")
    check(classpath.isNotEmpty()) {
        "Sample app entry \"$entry\" has no classpath; expected <composeVersion>=<classpath>"
    }
    return SampleAppBuild(composeVersion, classpath)
}
