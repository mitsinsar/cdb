package com.mitsinsar.cdb.cli.environment

import com.mitsinsar.cdb.cli.text.quoted

internal class EnvironmentText(
    private val names: EnvironmentNames,
) {
    fun notALocale(text: String): String =
        "${names.locale} needs a language tag such as de-DE or pt-BR, not ${quoted(text)}."

    fun localeExtension(text: String): String =
        "${names.locale} takes a language with an optional script and country, such as de-DE or zh-Hant-TW, " +
            "not ${quoted(text)}: extensions and private-use parts cannot be set at launch."

    fun notATimeZone(text: String): String =
        "${names.timeZone} needs a time zone ID such as Europe/Berlin or UTC, not ${quoted(text)}."

    fun notAScale(text: String): String = "${names.scale} needs a number from 1 to 4, such as 2, not ${quoted(text)}."

    fun fractionalScaleOnMac(text: String): String {
        val givenScale = "${names.scale}${names.valueSeparator}$text"
        return "macOS draws windows only at whole scales, so $givenScale would be ignored. Use 1, 2, 3 or 4."
    }

    fun givenTwice(setting: EnvironmentSetting): String =
        "Give ${setting.label} once: ${setting.nameIn(names)}, or ${names.jvmArg} " +
            "${systemPropertyPrefix(setting.property)}…, not both."

    fun relaunchToChange(jvmArg: String): String =
        "The app was launched with ${names.jvmArg} $jvmArg; relaunch it with cdb launch to change it."

    companion object {
        private const val SYSTEM_MEANING = "system means the machine's own setting."
        const val LOCALE_MEANING =
            "Language and region for the app, as a language tag such as de-DE, pt-BR or zh-Hant-TW " +
                "(de_DE is read as de-DE)."
        const val TIME_ZONE_MEANING = "Time zone for the app, such as Asia/Tokyo or UTC."
        const val SCALE_MEANING = "Display scale the app draws at, from 1 to 4. Whole numbers only on macOS."
        const val LOCALE_HELP = "$LOCALE_MEANING $SYSTEM_MEANING"
        const val TIME_ZONE_HELP = "$TIME_ZONE_MEANING $SYSTEM_MEANING"
        const val SCALE_HELP = "$SCALE_MEANING $SYSTEM_MEANING"
    }
}
