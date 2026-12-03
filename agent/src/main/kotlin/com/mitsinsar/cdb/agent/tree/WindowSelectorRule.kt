package com.mitsinsar.cdb.agent.tree

import com.mitsinsar.cdb.protocol.request.WindowSelector

internal fun isWindowSelectedBy(
    selector: WindowSelector,
    index: Int,
    title: String,
): Boolean =
    when (selector) {
        is WindowSelector.ByTitle -> title == selector.title
        is WindowSelector.ByIndex -> index == selector.index
    }
