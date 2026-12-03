package com.mitsinsar.cdb.agent.tree

import java.awt.IllegalComponentStateException
import java.awt.Point

internal fun readLocationOnScreen(readLocation: () -> Point?): Point? =
    try {
        readLocation()
    } catch (ignoredNotShowing: IllegalComponentStateException) {
        null
    }
