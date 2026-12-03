package com.mitsinsar.cdb.cli.window

import com.mitsinsar.cdb.cli.dump.windowLabel
import com.mitsinsar.cdb.cli.labelOf
import com.mitsinsar.cdb.cli.text.quoted
import com.mitsinsar.cdb.protocol.discovery.PortFile
import com.mitsinsar.cdb.protocol.request.WindowSelector
import com.mitsinsar.cdb.protocol.window.WindowInfo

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
