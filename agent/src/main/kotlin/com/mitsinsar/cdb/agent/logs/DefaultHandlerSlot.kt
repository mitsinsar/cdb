package com.mitsinsar.cdb.agent.logs

internal interface DefaultHandlerSlot {
    fun get(): Thread.UncaughtExceptionHandler?

    fun set(handler: Thread.UncaughtExceptionHandler?)
}

internal object SystemDefaultHandlerSlot : DefaultHandlerSlot {
    override fun get(): Thread.UncaughtExceptionHandler? = Thread.getDefaultUncaughtExceptionHandler()

    override fun set(handler: Thread.UncaughtExceptionHandler?) = Thread.setDefaultUncaughtExceptionHandler(handler)
}
