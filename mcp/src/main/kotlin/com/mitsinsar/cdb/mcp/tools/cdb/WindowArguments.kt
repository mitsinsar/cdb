package com.mitsinsar.cdb.mcp.tools.cdb

private val positionNames = listOf(ParameterName.X, ParameterName.Y)
private val sizeNames = listOf(ParameterName.WIDTH, ParameterName.HEIGHT)
private val timeoutNames = listOf(ParameterName.TIMEOUT_MS)

internal data class WindowValues(
    val app: String?,
    val window: String?,
    val x: Int?,
    val y: Int?,
    val width: Int?,
    val height: Int?,
    val timeoutMs: Long?,
)

internal fun windowRequestOf(
    action: WindowAction,
    values: WindowValues,
): ArgumentRead<WindowRequest> {
    val problem = misplacedProblem(action, values) ?: missingProblem(action, values)
    if (problem != null) return ArgumentRead.Invalid(problem)
    val request = WindowRequest(values.app, values.window, action, positionOf(values), sizeOf(values), values.timeoutMs)
    return ArgumentRead.Read(request)
}

private fun misplacedProblem(
    action: WindowAction,
    values: WindowValues,
): String? =
    when {
        action != WindowAction.MOVE && hasPosition(values) -> onlyWith(positionNames, WindowAction.MOVE)
        action != WindowAction.RESIZE && hasSize(values) -> onlyWith(sizeNames, WindowAction.RESIZE)
        action != WindowAction.CLOSE && values.timeoutMs != null -> onlyWith(timeoutNames, WindowAction.CLOSE)
        else -> null
    }

private fun missingProblem(
    action: WindowAction,
    values: WindowValues,
): String? =
    when {
        action == WindowAction.MOVE && positionOf(values) == null -> ArgumentText.needs(action.wireName, positionNames)
        action == WindowAction.RESIZE && sizeOf(values) == null -> ArgumentText.needs(action.wireName, sizeNames)
        else -> null
    }

private fun onlyWith(
    names: List<String>,
    action: WindowAction,
): String = ArgumentText.onlyWith(names, action.wireName)

private fun hasPosition(values: WindowValues): Boolean = values.x != null || values.y != null

private fun hasSize(values: WindowValues): Boolean = values.width != null || values.height != null

private fun positionOf(values: WindowValues): WindowPosition? {
    val x = values.x ?: return null
    val y = values.y ?: return null
    return WindowPosition(x, y)
}

private fun sizeOf(values: WindowValues): WindowSize? {
    val width = values.width ?: return null
    val height = values.height ?: return null
    return WindowSize(width, height)
}
