package dev.cdb.cli.environment

import dev.cdb.cli.text.quoted

internal object EnvironmentText {
    const val LOCALE_HELP =
        "Language and region for the app, as a language tag such as de-DE, pt-BR or zh-Hant-TW " +
            "(de_DE is read as de-DE). system means the machine's own setting."
    const val TIME_ZONE_HELP =
        "Time zone for the app, such as Asia/Tokyo or UTC. system means the machine's own setting."
    const val SCALE_HELP =
        "Display scale the app draws at, from 1 to 4. Whole numbers only on macOS. " +
            "system means the machine's own setting."

    fun notALocale(text: String): String =
        "$LOCALE_FLAG needs a language tag such as de-DE or pt-BR, not ${quoted(text)}."

    fun notATimeZone(text: String): String =
        "$TIME_ZONE_FLAG needs a time zone ID such as Europe/Berlin or UTC, not ${quoted(text)}."

    fun notAScale(text: String): String = "$SCALE_FLAG needs a number from 1 to 4, such as 2, not ${quoted(text)}."

    fun fractionalScaleOnMac(text: String): String =
        "macOS draws windows only at whole scales, so $SCALE_FLAG $text would be ignored. Use 1, 2, 3 or 4."

    fun givenTwice(setting: EnvironmentSetting): String =
        "Give ${setting.label} once: ${setting.flag}, or --jvm-arg ${systemPropertyPrefix(
            setting.property,
        )}…, not both."
}
