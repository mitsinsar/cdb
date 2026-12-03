package com.mitsinsar.cdb.agent.window

import java.awt.Frame

internal fun hasExtendedState(
    extendedState: Int,
    state: Int,
): Boolean = extendedState and state == state

internal fun minimisedState(extendedState: Int): Int = extendedState or Frame.ICONIFIED

internal fun unminimisedState(extendedState: Int): Int = extendedState and Frame.ICONIFIED.inv()
