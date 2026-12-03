package com.mitsinsar.cdb.agent.logs

internal object UncaughtPrinting : LineFilter {
    private val isPrinting = ThreadLocal<Boolean>()

    override fun isSkipped(): Boolean = isPrinting.get() == true

    fun <T> during(block: () -> T): T {
        val wasPrinting = isSkipped()
        isPrinting.set(true)
        try {
            return block()
        } finally {
            if (!wasPrinting) isPrinting.remove()
        }
    }
}
