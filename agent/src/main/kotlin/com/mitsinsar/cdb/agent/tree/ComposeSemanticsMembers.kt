package com.mitsinsar.cdb.agent.tree

import java.lang.reflect.Method

internal class SemanticsMembers(
    val configReading: ConfigReading,
    val configAccess: ConfigAccess,
    val keys: SemanticsKeys,
)

internal sealed interface ConfigReading {
    class Cached(
        val readConfig: Method,
    ) : ConfigReading

    class ThroughNode(
        val readNode: Method,
        val readConfig: Method,
    ) : ConfigReading
}

internal class ConfigAccess(
    val containsKey: Method,
    val readValue: Method,
)

internal class SemanticsKeys(
    val identity: IdentityKeys,
    val layers: LayerKeys,
    val toggles: ToggleKeys,
)

internal class IdentityKeys(
    val testTag: Any,
    val contentDescription: Any,
    val text: Any,
)

internal class LayerKeys(
    val isPopup: Any,
    val isDialog: Any,
)

internal class ToggleKeys(
    val toggleableState: Any?,
    val selected: Any?,
    val role: Any?,
)
