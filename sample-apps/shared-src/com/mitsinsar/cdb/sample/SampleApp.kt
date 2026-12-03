package com.mitsinsar.cdb.sample

private const val UI_DELAY_PROPERTY = "cdb.sample.uiDelayMs"
private const val SLOW_EXIT_PROPERTY = "cdb.sample.slowExitMs"
private const val NO_UI_DELAY_MS = 0L

// The UI lives in another file so that loading this class touches no Compose or AWT class before the delay.
fun main() {
    registerSlowExit()
    startChatterIfAsked()
    Thread.sleep(System.getProperty(UI_DELAY_PROPERTY)?.toLong() ?: NO_UI_DELAY_MS)
    runSampleUi()
}

private fun registerSlowExit() {
    val slowExitMs = System.getProperty(SLOW_EXIT_PROPERTY)?.toLong() ?: return
    Runtime.getRuntime().addShutdownHook(Thread { Thread.sleep(slowExitMs) })
}
