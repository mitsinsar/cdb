package dev.cdb.cli.environment

import java.time.ZoneId
import java.util.Locale

internal const val MIN_SCALE = 1.0
internal const val MAX_SCALE = 4.0
internal const val SYSTEM_SETTING = "system"

private const val MAC_OS_PREFIX = "mac"
private const val SHORTEST_LANGUAGE = 2
private const val LONGEST_LANGUAGE = 3

internal data class GivenEnvironment(
    val locale: String?,
    val timeZone: String?,
    val scale: String?,
    val names: EnvironmentNames,
) {
    companion object {
        val NONE = GivenEnvironment(locale = null, timeZone = null, scale = null, names = CLI_ENVIRONMENT_NAMES)
    }
}

internal sealed interface EnvironmentChoice {
    data class Chosen(
        val settings: EnvironmentSettings,
    ) : EnvironmentChoice

    sealed interface Refused : EnvironmentChoice {
        val message: String
    }

    data class Invalid(
        override val message: String,
    ) : Refused

    data class GivenTwice(
        override val message: String,
        val jvmArg: String,
    ) : Refused
}

internal fun chooseEnvironment(
    given: GivenEnvironment,
    jvmArgs: List<String>,
    osName: String,
): EnvironmentChoice {
    val locale = given.locale.unlessSystem()
    val timeZone = given.timeZone.unlessSystem()
    val scale = given.scale.unlessSystem()
    val settings = EnvironmentSettings(locale?.let(::normalisedTag), timeZone, scale)
    val text = EnvironmentText(given.names)
    val problem =
        locale?.let { tag -> localeProblem(tag, text) }
            ?: timeZone?.let { zone -> timeZoneProblem(zone, text) }
            ?: scale?.let { number -> scaleProblem(number, osName, text) }
    if (problem != null) return EnvironmentChoice.Invalid(problem)
    return givenTwiceRefusal(settings, jvmArgs, text) ?: EnvironmentChoice.Chosen(settings)
}

private fun String?.unlessSystem(): String? = this?.takeUnless { text -> text == SYSTEM_SETTING }

private fun normalisedTag(text: String): String = Locale.forLanguageTag(text.replace('_', '-')).toLanguageTag()

private fun localeProblem(
    given: String,
    text: EnvironmentText,
): String? {
    val tag = given.replace('_', '-')
    val locale = Locale.forLanguageTag(tag)
    val hasLanguage = locale.language.length in SHORTEST_LANGUAGE..LONGEST_LANGUAGE
    val isWholeTag = locale.toLanguageTag().equals(tag, ignoreCase = true)
    if (!hasLanguage || !isWholeTag) return text.notALocale(given)
    return text.localeExtension(given).takeIf { locale.extensionKeys.isNotEmpty() }
}

private fun timeZoneProblem(
    given: String,
    text: EnvironmentText,
): String? = text.notATimeZone(given).takeUnless { given in ZoneId.getAvailableZoneIds() }

private fun scaleProblem(
    given: String,
    osName: String,
    text: EnvironmentText,
): String? {
    val scale = given.toDoubleOrNull()
    if (scale == null || scale !in MIN_SCALE..MAX_SCALE) return text.notAScale(given)
    if (isMacOs(osName) && scale != Math.rint(scale)) return text.fractionalScaleOnMac(given)
    return null
}

private fun isMacOs(osName: String): Boolean = osName.lowercase().startsWith(MAC_OS_PREFIX)

private fun givenTwiceRefusal(
    settings: EnvironmentSettings,
    jvmArgs: List<String>,
    text: EnvironmentText,
): EnvironmentChoice.GivenTwice? {
    for (setting in givenSettings(settings)) {
        val jvmArg = jvmArgSetting(setting, jvmArgs) ?: continue
        return EnvironmentChoice.GivenTwice(text.givenTwice(setting), jvmArg)
    }
    return null
}

private fun jvmArgSetting(
    setting: EnvironmentSetting,
    jvmArgs: List<String>,
): String? =
    jvmArgs.firstOrNull { jvmArg ->
        setting.properties.any { property -> jvmArg.startsWith(systemPropertyPrefix(property)) }
    }
