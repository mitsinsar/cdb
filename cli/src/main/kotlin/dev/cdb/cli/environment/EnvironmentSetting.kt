package dev.cdb.cli.environment

internal enum class EnvironmentSetting(
    val label: String,
    val flag: String,
    val properties: List<String>,
) {
    LOCALE("the locale", LOCALE_FLAG, LOCALE_PROPERTIES),
    TIME_ZONE("the time zone", TIME_ZONE_FLAG, listOf(TIME_ZONE_PROPERTY)),
    SCALE("the scale", SCALE_FLAG, listOf(SCALE_PROPERTY)),
    ;

    val property: String get() = properties.first()
}

internal fun givenSettings(settings: EnvironmentSettings): List<EnvironmentSetting> =
    listOfNotNull(
        EnvironmentSetting.LOCALE.takeIf { settings.locale != null },
        EnvironmentSetting.TIME_ZONE.takeIf { settings.timeZone != null },
        EnvironmentSetting.SCALE.takeIf { settings.scale != null },
    )
