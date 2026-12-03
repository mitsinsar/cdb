package com.mitsinsar.cdb.agent.window

internal interface MinimisedWatch {
    fun hasReached(isMinimised: Boolean): Boolean

    fun stop()
}
