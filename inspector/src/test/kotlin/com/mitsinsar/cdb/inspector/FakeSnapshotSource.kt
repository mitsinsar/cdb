package com.mitsinsar.cdb.inspector

import com.mitsinsar.cdb.protocol.request.WindowSelector
import java.util.concurrent.CopyOnWriteArrayList
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit

const val CAPTURE_STARTED = "capture started"
const val CAPTURE_ENDED = "capture ended"
private const val GATE_TIMEOUT_SECONDS = 10L

class FakeSnapshotSource(
    private val gate: CountDownLatch = CountDownLatch(0),
) : SnapshotSource {
    @Volatile var nextCapture: Capture = Capture.Failed("No capture was set up.")

    @Volatile var listing: WindowListing = WindowListing.Unavailable("No listing was set up.")

    @Volatile var failure: RuntimeException? = null

    @Volatile var listingFailure: RuntimeException? = null

    val askedWindows: MutableList<WindowSelector?> = CopyOnWriteArrayList()
    val events: MutableList<String> = CopyOnWriteArrayList()
    val captureStarted = CountDownLatch(1)

    override fun capture(window: WindowSelector?): Capture {
        askedWindows += window
        events += CAPTURE_STARTED
        captureStarted.countDown()
        gate.await(GATE_TIMEOUT_SECONDS, TimeUnit.SECONDS)
        events += CAPTURE_ENDED
        failure?.let { error -> throw error }
        return nextCapture
    }

    override fun windows(): WindowListing {
        listingFailure?.let { error -> throw error }
        return listing
    }
}
