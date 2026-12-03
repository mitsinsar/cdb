package com.mitsinsar.cdb.agent.tree

import com.mitsinsar.cdb.protocol.tree.LayerKind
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
private const val READ_CACHED_CONFIG_METHOD = "getSemanticsConfig"
private const val READ_NODE_METHOD = "getSemanticsNode"
private const val READ_CONFIG_METHOD = "getConfig"
private const val CONTAINS_KEY_METHOD = "contains"
private const val READ_VALUE_METHOD = "get"
private const val TEST_TAG_KEY_METHOD = "getTestTag"
private const val CONTENT_DESCRIPTION_KEY_METHOD = "getContentDescription"
private const val TEXT_KEY_METHOD = "getText"
private const val IS_POPUP_KEY_METHOD = "getIsPopup"
private const val IS_DIALOG_KEY_METHOD = "getIsDialog"

// Compose internal API: ComposeAccessible is Kotlin-internal, in androidx.compose.ui.platform.a11y from 1.6 and in
// androidx.compose.ui.platform before, so it is reached by reflection. Its merged semantics configuration comes from
// ComposeAccessible.getSemanticsConfig(), which Compose caches, where it is public (1.11 and newer). Before 1.11 it is
// private, so the same configuration is built through ComposeAccessible.getSemanticsNode() and
// SemanticsNode.getConfig(), public on every version. Values are read with SemanticsConfiguration.contains and get and
// the public SemanticsProperties.TestTag, ContentDescription, Text, IsPopup and IsDialog keys (Compose's skiko Popup
// and in-window Dialog set the last two). Checked against Compose Desktop 1.5.12, 1.6.11 and 1.12.2. Reflection by
// name also keeps the agent's relocated Kotlin types out of every call. Any exception or LinkageError means
// "unreadable", never an error in the tree walk.
internal object ComposeSemantics {
    fun isComposeNode(accessible: Accessible): Boolean = accessible.javaClass.name in composeAccessibleClasses

    fun resolve(composeAccessibleClass: Class<*>): SemanticsMembers? =
        nullOnFailure {
            MemberLookup.lookUp(composeAccessibleClass)
        }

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

    private fun readConfig(
        configReading: ConfigReading,
        accessible: Accessible,
    ): Any? =
        when (configReading) {
            is ConfigReading.Cached -> configReading.readConfig.invoke(accessible)
            is ConfigReading.ThroughNode -> readConfigThroughNode(configReading, accessible)
        }

    private fun readConfigThroughNode(
        configReading: ConfigReading.ThroughNode,
        accessible: Accessible,
    ): Any? {
        val node = configReading.readNode.invoke(accessible) ?: return null
        return configReading.readConfig.invoke(node)
    }

    private fun readOrNull(
        members: SemanticsMembers,
        accessible: Accessible,
    ): NodeSemantics.Read? {
        val config = readConfig(members.configReading, accessible) ?: return null
        return NodeSemantics.Read(
            contentDescriptions = readStrings(members, config, members.keys.names.contentDescription),
            texts = readStrings(members, config, members.keys.names.text),
            testTag = readValue(members, config, members.keys.testTag) as? String,
            layerKind = readLayerKind(members, config),
        )
    }

    private fun readLayerKind(
        members: SemanticsMembers,
        config: Any,
    ): LayerKind? {
        if (hasKey(members, config, members.keys.layers.isDialog)) return LayerKind.DIALOG
        if (hasKey(members, config, members.keys.layers.isPopup)) return LayerKind.POPUP
        return null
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
        if (!hasKey(members, config, key)) return null
        return members.configAccess.readValue.invoke(config, key)
    }
}

private fun hasKey(
    members: SemanticsMembers,
    config: Any,
    key: Any,
): Boolean = members.configAccess.containsKey.invoke(config, key) == true

private object MemberLookup {
    fun lookUp(composeAccessibleClass: Class<*>): SemanticsMembers {
        val loader = composeAccessibleClass.classLoader
        val configurationClass = Class.forName(SEMANTICS_CONFIGURATION_CLASS, false, loader)
        val keyClass = Class.forName(SEMANTICS_PROPERTY_KEY_CLASS, false, loader)
        return SemanticsMembers(
            configReading = lookUpConfigReading(composeAccessibleClass),
            configAccess =
                ConfigAccess(
                    containsKey = configurationClass.getMethod(CONTAINS_KEY_METHOD, keyClass),
                    readValue = configurationClass.getMethod(READ_VALUE_METHOD, keyClass),
                ),
            keys = lookUpKeys(loader, keyClass),
        )
    }

    private fun lookUpConfigReading(composeAccessibleClass: Class<*>): ConfigReading {
        val cachedConfig =
            composeAccessibleClass.methods.firstOrNull { method ->
                method.name == READ_CACHED_CONFIG_METHOD && method.parameterCount == 0
            }
        if (cachedConfig != null) return ConfigReading.Cached(cachedConfig)
        val nodeClass = Class.forName(SEMANTICS_NODE_CLASS, false, composeAccessibleClass.classLoader)
        return ConfigReading.ThroughNode(
            readNode = composeAccessibleClass.getMethod(READ_NODE_METHOD),
            readConfig = nodeClass.getMethod(READ_CONFIG_METHOD),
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
            names =
                NameKeys(
                    contentDescription = readKey(CONTENT_DESCRIPTION_KEY_METHOD),
                    text = readKey(TEXT_KEY_METHOD),
                ),
            layers = LayerKeys(isPopup = readKey(IS_POPUP_KEY_METHOD), isDialog = readKey(IS_DIALOG_KEY_METHOD)),
        )
    }
}
