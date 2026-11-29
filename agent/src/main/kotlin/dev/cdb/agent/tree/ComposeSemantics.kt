package dev.cdb.agent.tree

import java.lang.reflect.Method
import javax.accessibility.Accessible

private val composeAccessibleClasses =
    setOf(
        "androidx.compose.ui.platform.a11y.ComposeAccessible",
        "androidx.compose.ui.platform.ComposeAccessible",
    )
private const val SEMANTICS_PROPERTIES_CLASS = "androidx.compose.ui.semantics.SemanticsProperties"
private const val SEMANTICS_CONFIGURATION_CLASS = "androidx.compose.ui.semantics.SemanticsConfiguration"
private const val SEMANTICS_PROPERTY_KEY_CLASS = "androidx.compose.ui.semantics.SemanticsPropertyKey"
private const val SEMANTICS_NODE_CLASS = "androidx.compose.ui.semantics.SemanticsNode"
private const val KOTLIN_OBJECT_INSTANCE_FIELD = "INSTANCE"
private const val READ_NODE_METHOD = "getSemanticsNode"
private const val READ_CONFIG_METHOD = "getConfig"
private const val CONTAINS_KEY_METHOD = "contains"
private const val READ_VALUE_METHOD = "get"
private const val TEST_TAG_KEY_METHOD = "getTestTag"
private const val CONTENT_DESCRIPTION_KEY_METHOD = "getContentDescription"
private const val TEXT_KEY_METHOD = "getText"

internal class SemanticsMembers(
    val nodeConfigAccess: NodeConfigAccess,
    val configAccess: ConfigAccess,
    val keys: SemanticsKeys,
)

internal class NodeConfigAccess(
    val readNode: Method,
    val readConfig: Method,
)

internal class ConfigAccess(
    val containsKey: Method,
    val readValue: Method,
)

internal class SemanticsKeys(
    val testTag: Any,
    val contentDescription: Any,
    val text: Any,
)

// Compose internal API: ComposeAccessible is Kotlin-internal, in androidx.compose.ui.platform.a11y from 1.6 and in
// androidx.compose.ui.platform before, so it is reached by reflection: ComposeAccessible.getSemanticsNode() and
// SemanticsNode.getConfig(), then SemanticsConfiguration.contains and get with the public SemanticsProperties.TestTag,
// ContentDescription and Text keys. ComposeAccessible's own getSemanticsConfig() returns the same merged configuration
// but is private before 1.11, while getSemanticsNode() and getConfig() are public on every version. Checked against
// Compose Desktop 1.5.12, 1.6.11 and 1.12.2.
// Reflection by name also keeps the agent's relocated Kotlin types out of every call. Any exception or LinkageError
// means "unreadable", never an error in the tree walk.
internal object ComposeSemantics {
    fun isComposeNode(accessible: Accessible): Boolean = accessible.javaClass.name in composeAccessibleClasses

    fun resolve(composeAccessibleClass: Class<*>): SemanticsMembers? = nullOnFailure { lookUp(composeAccessibleClass) }

    fun read(
        members: SemanticsMembers,
        accessible: Accessible,
    ): NodeSemantics.Read? = nullOnFailure { readOrNull(members, accessible) }

    private inline fun <T> nullOnFailure(readFromCompose: () -> T): T? =
        try {
            readFromCompose()
        } catch (ignoredChangedApi: Exception) {
            null
        } catch (ignoredMissingApi: LinkageError) {
            null
        }

    private fun lookUp(composeAccessibleClass: Class<*>): SemanticsMembers {
        val loader = composeAccessibleClass.classLoader
        val configurationClass = Class.forName(SEMANTICS_CONFIGURATION_CLASS, false, loader)
        val keyClass = Class.forName(SEMANTICS_PROPERTY_KEY_CLASS, false, loader)
        return SemanticsMembers(
            nodeConfigAccess =
                NodeConfigAccess(
                    readNode = composeAccessibleClass.getMethod(READ_NODE_METHOD),
                    readConfig = Class.forName(SEMANTICS_NODE_CLASS, false, loader).getMethod(READ_CONFIG_METHOD),
                ),
            configAccess =
                ConfigAccess(
                    containsKey = configurationClass.getMethod(CONTAINS_KEY_METHOD, keyClass),
                    readValue = configurationClass.getMethod(READ_VALUE_METHOD, keyClass),
                ),
            keys = lookUpKeys(loader, keyClass),
        )
    }

    private fun lookUpKeys(
        loader: ClassLoader?,
        keyClass: Class<*>,
    ): SemanticsKeys {
        val propertiesClass = Class.forName(SEMANTICS_PROPERTIES_CLASS, false, loader)
        val properties = propertiesClass.getField(KOTLIN_OBJECT_INSTANCE_FIELD).get(null)
        val readKey = { getterName: String -> keyClass.cast(propertiesClass.getMethod(getterName).invoke(properties)) }
        return SemanticsKeys(
            testTag = readKey(TEST_TAG_KEY_METHOD),
            contentDescription = readKey(CONTENT_DESCRIPTION_KEY_METHOD),
            text = readKey(TEXT_KEY_METHOD),
        )
    }

    private fun readOrNull(
        members: SemanticsMembers,
        accessible: Accessible,
    ): NodeSemantics.Read? {
        val node = members.nodeConfigAccess.readNode.invoke(accessible) ?: return null
        val config = members.nodeConfigAccess.readConfig.invoke(node) ?: return null
        return NodeSemantics.Read(
            contentDescriptions = readStrings(members, config, members.keys.contentDescription),
            texts = readStrings(members, config, members.keys.text),
            testTag = readValue(members, config, members.keys.testTag) as? String,
        )
    }

    private fun readStrings(
        members: SemanticsMembers,
        config: Any,
        key: Any,
    ): List<String>? {
        val values = readValue(members, config, key) as? List<*> ?: return null
        return values.mapNotNull { value -> value?.toString() }
    }

    private fun readValue(
        members: SemanticsMembers,
        config: Any,
        key: Any,
    ): Any? {
        val access = members.configAccess
        if (access.containsKey.invoke(config, key) != true) return null
        return access.readValue.invoke(config, key)
    }
}
