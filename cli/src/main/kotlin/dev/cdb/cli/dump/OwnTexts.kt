package dev.cdb.cli.dump

import dev.cdb.protocol.tree.UiNode

internal fun ownTexts(node: UiNode): List<String> = listOfNotNull(node.name, node.testTag, node.value)
