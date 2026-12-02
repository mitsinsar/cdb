package dev.cdb.inspector.audit

import dev.cdb.protocol.tree.UiNode

enum class LabelProblem(
    val wireName: String,
) {
    UNLABELLED_CONTROL("unlabelledControl"),
    UNNAMED_ELEMENT("unnamedElement"),
}

data class LabelFinding(
    val problem: LabelProblem,
    val node: UiNode,
    val path: List<Int>,
)
