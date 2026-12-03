package com.mitsinsar.cdb.cli.stop

import java.util.Optional
import java.util.concurrent.CompletableFuture
import java.util.concurrent.TimeUnit
import java.util.concurrent.TimeoutException
import java.util.stream.Stream

internal enum class Signal { TERMINATE, FORCE }

internal class FakeClock {
    var nowMs = 0L
}

internal class FakeProcess(
    private val pid: Long,
    private val quitsOn: Signal?,
    private val clock: FakeClock,
) : ProcessHandle {
    val signals = mutableListOf<Signal>()
    val waitsMs = mutableListOf<Long>()
    private val exit = TimedExit()

    override fun pid(): Long = pid

    override fun parent(): Optional<ProcessHandle> = Optional.empty()

    override fun children(): Stream<ProcessHandle> = Stream.empty()

    override fun descendants(): Stream<ProcessHandle> = Stream.empty()

    override fun info(): ProcessHandle.Info = throw UnsupportedOperationException("AppStopper reads no process info")

    override fun onExit(): CompletableFuture<ProcessHandle> = exit

    override fun supportsNormalTermination(): Boolean = true

    override fun destroy(): Boolean = receive(Signal.TERMINATE)

    override fun destroyForcibly(): Boolean = receive(Signal.FORCE)

    override fun isAlive(): Boolean = !exit.isDone

    override fun compareTo(other: ProcessHandle): Int = pid.compareTo(other.pid())

    private fun receive(signal: Signal): Boolean {
        signals += signal
        if (signal == quitsOn) exit.complete(this)
        return true
    }

    private inner class TimedExit : CompletableFuture<ProcessHandle>() {
        override fun get(
            timeout: Long,
            unit: TimeUnit,
        ): ProcessHandle {
            val waitMs = unit.toMillis(timeout)
            waitsMs += waitMs
            if (isDone) return join()
            clock.nowMs += waitMs
            throw TimeoutException()
        }
    }
}
