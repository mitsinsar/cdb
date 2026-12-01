package dev.cdb.sample

import java.nio.file.Files
import java.nio.file.Path
import java.util.logging.Logger

private const val CHATTER_PROPERTY = "cdb.sample.chatter"
private const val START_FILE_PROPERTY = "cdb.sample.chatterStartFile"
private const val START_POLL_MS = 20L
private const val CHATTER_INTERVAL_MS = 200L
private const val WARNING_EVERY_TICKS = 5
private const val THROW_AT_TICK = 10
private const val LOGGER_NAME = "cdb.sample"

// Touches no Compose or AWT class, so it can start before the UI like the other sample switches.
fun startChatterIfAsked() {
    if (!System.getProperty(CHATTER_PROPERTY).toBoolean()) return
    Thread(::chatter, "cdb-sample-chatter").apply { isDaemon = true }.start()
}

private fun chatter() {
    awaitStartFile()
    val logger = Logger.getLogger(LOGGER_NAME)
    var tick = 0
    while (true) {
        tick++
        println("cdb-sample: tick $tick")
        if (tick % WARNING_EVERY_TICKS == 0) logger.warning("cdb-sample: warning $tick")
        if (tick == THROW_AT_TICK) startThrower()
        Thread.sleep(CHATTER_INTERVAL_MS)
    }
}

private fun awaitStartFile() {
    val startFile = System.getProperty(START_FILE_PROPERTY)?.let(Path::of) ?: return
    while (!Files.exists(startFile)) Thread.sleep(START_POLL_MS)
}

private fun startThrower() {
    Thread({ throw IllegalStateException("cdb-sample: boom") }, "cdb-sample-thrower").start()
}
