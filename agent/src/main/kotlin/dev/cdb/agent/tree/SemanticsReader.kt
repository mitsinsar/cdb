package dev.cdb.agent.tree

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
    ) : NodeSemantics
}
