package com.mitsinsar.cdb.agent.logs

import java.util.logging.Handler
import java.util.logging.Logger

private const val ROOT_LOGGER_NAME = ""

internal interface RootHandlers {
    fun add(handler: Handler)

    fun remove(handler: Handler)
}

internal object SystemRootHandlers : RootHandlers {
    override fun add(handler: Handler) = Logger.getLogger(ROOT_LOGGER_NAME).addHandler(handler)

    override fun remove(handler: Handler) = Logger.getLogger(ROOT_LOGGER_NAME).removeHandler(handler)
}
