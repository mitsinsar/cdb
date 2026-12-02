package dev.cdb.cli.window

import dev.cdb.cli.dump.windowLabel
import dev.cdb.cli.labelOf
import dev.cdb.cli.text.quoted
import dev.cdb.protocol.discovery.PortFile
import dev.cdb.protocol.request.WindowSelector
import dev.cdb.protocol.window.WindowInfo

private const val WINDOW_WORD = "window"

internal fun windowName(info: WindowInfo): String {
    if (info.title.isEmpty()) return windowLabel(info.index)
    return "${windowLabel(info.index)} ${quoted(info.title)}"
}

internal fun windowNameOf(selector: WindowSelector?): String =
    when (selector) {
        is WindowSelector.ByIndex -> windowLabel(selector.index)
        is WindowSelector.ByTitle -> "$WINDOW_WORD ${quoted(selector.title)}"
        null -> WindowCloseText.ONLY_WINDOW
    }

internal fun windowSubject(
    info: WindowInfo,
    app: PortFile,
): String = "${windowName(info)} of ${labelOf(app)}"
