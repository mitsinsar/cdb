package com.mitsinsar.cdb.agent.tree

import com.mitsinsar.cdb.protocol.tree.LayerKind
import javax.accessibility.Accessible

internal interface SemanticsReader {
    val isSemanticsUnavailable: Boolean

    fun read(accessible: Accessible): NodeSemantics
}

internal sealed interface NodeSemantics {
    data object NotCompose : NodeSemantics

    data object Unreadable : NodeSemantics

    data class Read(
        val contentDescriptions: List<String>?,
        val texts: List<String>?,
        val testTag: String?,
        val layerKind: LayerKind?,
        val toggleState: ToggleRead? = null,
        val isSelected: Boolean? = null,
        val roleName: String? = null,
    ) : NodeSemantics
}
