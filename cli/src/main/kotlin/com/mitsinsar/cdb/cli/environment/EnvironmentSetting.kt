package com.mitsinsar.cdb.cli.environment

internal enum class EnvironmentSetting(
    val label: String,
    val properties: List<String>,
) {
    LOCALE("the locale", LOCALE_PROPERTIES),
    TIME_ZONE("the time zone", listOf(TIME_ZONE_PROPERTY)),
    SCALE("the scale", listOf(SCALE_PROPERTY)),
    ;

    val property: String get() = properties.first()

    fun nameIn(names: EnvironmentNames): String =
        when (this) {
            LOCALE -> names.locale
            TIME_ZONE -> names.timeZone
            SCALE -> names.scale
        }
}

internal fun givenSettings(settings: EnvironmentSettings): List<EnvironmentSetting> =
    listOfNotNull(
        EnvironmentSetting.LOCALE.takeIf { settings.locale != null },
        EnvironmentSetting.TIME_ZONE.takeIf { settings.timeZone != null },
        EnvironmentSetting.SCALE.takeIf { settings.scale != null },
    )
