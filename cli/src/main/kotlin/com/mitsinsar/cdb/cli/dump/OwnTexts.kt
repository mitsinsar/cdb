package com.mitsinsar.cdb.cli.dump

import com.mitsinsar.cdb.protocol.tree.UiNode

internal fun ownTexts(node: UiNode): List<String> = listOfNotNull(node.name, node.testTag, node.value)
