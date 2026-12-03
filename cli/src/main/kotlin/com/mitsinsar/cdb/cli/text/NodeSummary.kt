package com.mitsinsar.cdb.cli.text

import com.mitsinsar.cdb.protocol.tree.UiNode

internal fun summarize(node: UiNode): String =
    listOfNotNull(roleAndName(node).ifEmpty { null }, "at ${pointText(node.bounds.center)}").joinToString(" ")

internal fun matchSummary(node: UiNode): String =
    listOfNotNull(summarize(node), node.layer?.let(::bracketedLayerText)).joinToString(" ")

internal fun roleAndName(node: UiNode): String = roleAndName(node.role, node.name)

internal fun roleAndName(
    role: String,
    name: String?,
): String =
    listOfNotNull(
        role.ifEmpty { null },
        name?.ifEmpty { null }?.let(::quoted),
    ).joinToString(" ")
