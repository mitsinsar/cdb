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
    val testTag: Any,
    val names: NameKeys,
    val layers: LayerKeys,
)

internal class NameKeys(
    val contentDescription: Any,
    val text: Any,
)

internal class LayerKeys(
    val isPopup: Any,
    val isDialog: Any,
)
