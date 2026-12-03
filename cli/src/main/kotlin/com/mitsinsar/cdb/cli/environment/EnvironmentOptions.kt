package com.mitsinsar.cdb.cli.environment

import java.util.Locale

internal const val LANGUAGE_PROPERTY = "user.language"
internal const val COUNTRY_PROPERTY = "user.country"
internal const val SCRIPT_PROPERTY = "user.script"
internal const val VARIANT_PROPERTY = "user.variant"
internal const val TIME_ZONE_PROPERTY = "user.timezone"
internal const val SCALE_PROPERTY = "sun.java2d.uiScale"

internal val LOCALE_PROPERTIES = listOf(LANGUAGE_PROPERTY, COUNTRY_PROPERTY, SCRIPT_PROPERTY, VARIANT_PROPERTY)

internal fun jvmOptionsOf(settings: EnvironmentSettings): List<String> =
    settings.locale?.let(::localeOptions).orEmpty() +
        listOfNotNull(
            settings.timeZone?.let { zone -> systemProperty(TIME_ZONE_PROPERTY, zone) },
            settings.scale?.let { scale -> systemProperty(SCALE_PROPERTY, scale) },
        )

internal fun systemPropertyPrefix(property: String): String = "-D$property="

private fun localeOptions(tag: String): List<String> {
    val locale = Locale.forLanguageTag(tag)
    val parts = listOf(locale.language, locale.country, locale.script, locale.variant)
    return LOCALE_PROPERTIES
        .zip(parts)
        .filter { (_, value) -> value.isNotEmpty() }
        .map { (property, value) -> systemProperty(property, value) }
}

private fun systemProperty(
    property: String,
    value: String,
): String = "${systemPropertyPrefix(property)}$value"
