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
) {
    companion object {
        val NONE = GivenEnvironment(locale = null, timeZone = null, scale = null)
    }
}

internal sealed interface EnvironmentChoice {
    data class Chosen(
        val settings: EnvironmentSettings,
    ) : EnvironmentChoice

    data class Refused(
        val message: String,
    ) : EnvironmentChoice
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
    val problem =
        locale?.let(::localeProblem)
            ?: timeZone?.let(::timeZoneProblem)
            ?: scale?.let { text -> scaleProblem(text, osName) }
            ?: givenTwiceProblem(settings, jvmArgs)
    if (problem != null) return EnvironmentChoice.Refused(problem)
    return EnvironmentChoice.Chosen(settings)
}

private fun String?.unlessSystem(): String? = this?.takeUnless { text -> text == SYSTEM_SETTING }

private fun normalisedTag(text: String): String = Locale.forLanguageTag(text.replace('_', '-')).toLanguageTag()

private fun localeProblem(text: String): String? {
    val tag = text.replace('_', '-')
    val locale = Locale.forLanguageTag(tag)
    val hasLanguage = locale.language.length in SHORTEST_LANGUAGE..LONGEST_LANGUAGE
    val isWholeTag = locale.toLanguageTag().equals(tag, ignoreCase = true)
    return EnvironmentText.notALocale(text).takeUnless { hasLanguage && isWholeTag }
}

private fun timeZoneProblem(text: String): String? =
    EnvironmentText.notATimeZone(text).takeUnless { text in ZoneId.getAvailableZoneIds() }

private fun scaleProblem(
    text: String,
    osName: String,
): String? {
    val scale = text.toDoubleOrNull()
    if (scale == null || scale !in MIN_SCALE..MAX_SCALE) return EnvironmentText.notAScale(text)
    if (isMacOs(osName) && scale != Math.rint(scale)) return EnvironmentText.fractionalScaleOnMac(text)
    return null
}

private fun isMacOs(osName: String): Boolean = osName.lowercase().startsWith(MAC_OS_PREFIX)

private fun givenTwiceProblem(
    settings: EnvironmentSettings,
    jvmArgs: List<String>,
): String? {
    val twice = givenSettings(settings).firstOrNull { setting -> isAlsoAJvmArg(setting, jvmArgs) } ?: return null
    return EnvironmentText.givenTwice(twice)
}

private fun isAlsoAJvmArg(
    setting: EnvironmentSetting,
    jvmArgs: List<String>,
): Boolean =
    setting.properties.any { property -> jvmArgs.any { jvmArg -> jvmArg.startsWith(systemPropertyPrefix(property)) } }
