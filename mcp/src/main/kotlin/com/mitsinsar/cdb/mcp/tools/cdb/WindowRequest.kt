package com.mitsinsar.cdb.mcp.tools.cdb

enum class WindowAction(
    val wireName: String,
) {
    FOCUS("focus"),
    MOVE("move"),
    RESIZE("resize"),
    MINIMISE("minimise"),
    RESTORE("restore"),
    CLOSE("close"),
}

data class WindowPosition(
    val x: Int,
    val y: Int,
)

data class WindowSize(
    val width: Int,
    val height: Int,
)

data class WindowRequest(
    val app: String? = null,
    val window: String? = null,
    val action: WindowAction,
    val position: WindowPosition? = null,
    val size: WindowSize? = null,
    val timeoutMs: Long? = null,
)
