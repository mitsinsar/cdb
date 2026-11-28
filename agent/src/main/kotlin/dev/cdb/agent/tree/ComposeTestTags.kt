package dev.cdb.agent.tree

import java.lang.reflect.Method
import javax.accessibility.Accessible

private const val COMPOSE_ACCESSIBLE_CLASS = "androidx.compose.ui.platform.a11y.ComposeAccessible"
private const val SEMANTICS_PROPERTIES_CLASS = "androidx.compose.ui.semantics.SemanticsProperties"
private const val SEMANTICS_CONFIGURATION_CLASS = "androidx.compose.ui.semantics.SemanticsConfiguration"
private const val SEMANTICS_PROPERTY_KEY_CLASS = "androidx.compose.ui.semantics.SemanticsPropertyKey"
private const val KOTLIN_OBJECT_INSTANCE_FIELD = "INSTANCE"
private const val READ_CONFIG_METHOD = "getSemanticsConfig"
private const val CONTAINS_KEY_METHOD = "contains"
private const val READ_VALUE_METHOD = "get"
private const val TEST_TAG_KEY_METHOD = "getTestTag"

internal class ComposeTestTags : TestTagReader {
    @Volatile
    private var lookup: SemanticsLookup = SemanticsLookup.NotTried

    override val canReadTags: Boolean
        get() = lookup is SemanticsLookup.Resolved

    override fun readTag(accessible: Accessible): String? {
        if (accessible.javaClass.name != COMPOSE_ACCESSIBLE_CLASS) return null
        val semantics = semanticsFor(accessible.javaClass) ?: return null
        return ComposeSemantics.readTag(semantics, accessible)
    }

    private fun semanticsFor(composeAccessibleClass: Class<*>): TestTagSemantics? {
        if (lookup == SemanticsLookup.NotTried) lookup = ComposeSemantics.resolve(composeAccessibleClass)
        return (lookup as? SemanticsLookup.Resolved)?.semantics
    }
}

private sealed interface SemanticsLookup {
    data object NotTried : SemanticsLookup

    data class Resolved(
        val semantics: TestTagSemantics,
    ) : SemanticsLookup

    data object Unavailable : SemanticsLookup
}

private class TestTagSemantics(
    val readConfig: Method,
    val testTagInConfig: ConfigEntry,
)

private class ConfigEntry(
    val key: Any,
    val containsKey: Method,
    val readValue: Method,
)

// Compose internal API: androidx.compose.ui.platform.a11y.ComposeAccessible is Kotlin-internal, so it is reached by
// reflection: ComposeAccessible.getSemanticsConfig(), then SemanticsConfiguration.contains/get with the public
// SemanticsProperties.TestTag key. Checked against Compose Desktop 1.12.2. Reflection by name also keeps the agent's
// relocated Kotlin types out of every call. Any failure means "no tag", never an error in the tree walk.
private object ComposeSemantics {
    fun resolve(composeAccessibleClass: Class<*>): SemanticsLookup =
        try {
            SemanticsLookup.Resolved(lookUp(composeAccessibleClass))
        } catch (ignoredMissingApi: ReflectiveOperationException) {
            SemanticsLookup.Unavailable
        } catch (ignoredMissingApi: LinkageError) {
            SemanticsLookup.Unavailable
        } catch (ignoredUnexpectedApi: ClassCastException) {
            SemanticsLookup.Unavailable
        } catch (ignoredRefusedAccess: SecurityException) {
            SemanticsLookup.Unavailable
        }

    fun readTag(
        semantics: TestTagSemantics,
        accessible: Accessible,
    ): String? =
        try {
            readTagOrNull(semantics, accessible)
        } catch (ignoredUnreadableTag: ReflectiveOperationException) {
            null
        } catch (ignoredUnreadableTag: LinkageError) {
            null
        } catch (ignoredUnreadableTag: IllegalArgumentException) {
            null
        } catch (ignoredUnreadableTag: SecurityException) {
            null
        }

    private fun lookUp(composeAccessibleClass: Class<*>): TestTagSemantics {
        val loader = composeAccessibleClass.classLoader
        val propertiesClass = Class.forName(SEMANTICS_PROPERTIES_CLASS, false, loader)
        val configurationClass = Class.forName(SEMANTICS_CONFIGURATION_CLASS, false, loader)
        val keyClass = Class.forName(SEMANTICS_PROPERTY_KEY_CLASS, false, loader)
        val properties = propertiesClass.getField(KOTLIN_OBJECT_INSTANCE_FIELD).get(null)
        val testTagInConfig =
            ConfigEntry(
                key = keyClass.cast(propertiesClass.getMethod(TEST_TAG_KEY_METHOD).invoke(properties)),
                containsKey = configurationClass.getMethod(CONTAINS_KEY_METHOD, keyClass),
                readValue = configurationClass.getMethod(READ_VALUE_METHOD, keyClass),
            )
        return TestTagSemantics(composeAccessibleClass.getMethod(READ_CONFIG_METHOD), testTagInConfig)
    }

    private fun readTagOrNull(
        semantics: TestTagSemantics,
        accessible: Accessible,
    ): String? {
        val config = semantics.readConfig.invoke(accessible) ?: return null
        val entry = semantics.testTagInConfig
        if (entry.containsKey.invoke(config, entry.key) != true) return null
        return entry.readValue.invoke(config, entry.key) as? String
    }
}
