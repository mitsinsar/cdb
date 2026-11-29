package dev.cdb.mcp.tools.cdb

internal data class InputTarget(
    val text: String?,
    val tag: String?,
    val contains: Boolean,
    val index: Int?,
)

internal data class InputTargetNames(
    val textName: String,
    val tagName: String,
)

internal val INTO_NAMES = InputTargetNames(ParameterName.INTO, ParameterName.INTO_TAG)

internal val ON_NAMES = InputTargetNames(ParameterName.ON, ParameterName.ON_TAG)

internal fun inputTargetProblem(
    target: InputTarget,
    names: InputTargetNames,
): String? {
    val hasElement = target.text != null || target.tag != null
    if (target.text != null && target.tag != null) return ArgumentText.atMostOne(listOf(names.textName, names.tagName))
    if (target.contains && target.text == null) return ArgumentText.containsNeedsText(names.textName)
    if (target.index != null && !hasElement) return ArgumentText.indexNeedsElement(names.textName, names.tagName)
    return null
}
