package dev.cdb.sample

private const val UI_DELAY_PROPERTY = "cdb.sample.uiDelayMs"
private const val NO_UI_DELAY_MS = 0L

// The UI lives in another file so that loading this class touches no Compose or AWT class before the delay.
fun main() {
    Thread.sleep(System.getProperty(UI_DELAY_PROPERTY)?.toLong() ?: NO_UI_DELAY_MS)
    runSampleUi()
}
