@file:OptIn(InternalCdbApi::class)

package com.mitsinsar.cdb.integration

import com.mitsinsar.cdb.client.InternalCdbApi
import com.mitsinsar.cdb.client.connection.ClientResult
import com.mitsinsar.cdb.protocol.DecodeResult
import com.mitsinsar.cdb.protocol.ProtocolVersion
import com.mitsinsar.cdb.protocol.request.Command
import com.mitsinsar.cdb.protocol.request.Request
import com.mitsinsar.cdb.protocol.request.RequestCodec
import com.mitsinsar.cdb.protocol.request.WaitCondition
import com.mitsinsar.cdb.protocol.response.AgentError
import com.mitsinsar.cdb.protocol.response.CommandResult
import com.mitsinsar.cdb.protocol.response.Response
import com.mitsinsar.cdb.protocol.response.ResponseCodec
import com.mitsinsar.cdb.protocol.response.WaitOutcome
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.io.TempDir
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.MethodSource
import java.net.InetAddress
import java.net.Socket
import java.nio.charset.StandardCharsets
import java.nio.file.Path
import java.util.concurrent.CompletableFuture
import java.util.concurrent.Executors
import java.util.concurrent.TimeUnit

private const val SLOTS_FULL_MESSAGE = "The agent is already serving 2 waits"
private const val WAITS_SENT = 3
private const val LONG_WAIT_MS = 60_000L
private const val SHORT_WAIT_MS = 200L
private const val PROMPT_ANSWER_MS = 2_000L
private const val NEVER_SHOWN = "Never shown"
private const val REQUEST_ID = 1L
private const val NANOS_PER_MILLI = 1_000_000L

class WaitLimitsTest {
    @ParameterizedTest
    @MethodSource(SAMPLE_APPS_SOURCE)
    fun `refuses a third concurrent wait`(
        sample: SampleAppBuild,
        @TempDir cdbHome: Path,
    ) {
        val firstAnswer =
            SampleAppProcess.start(sample, cdbHome).use { app ->
                app.awaitReady()
                LongWaits.open(app).use(LongWaits::awaitFirstAnswer)
            }

        assertEquals(SLOTS_FULL_MESSAGE, (errorOf(firstAnswer) as? AgentError.Timeout)?.message, "Answer: $firstAnswer")
    }

    @ParameterizedTest
    @MethodSource(SAMPLE_APPS_SOURCE)
    fun `stops the wait when the client disconnects`(
        sample: SampleAppBuild,
        @TempDir cdbHome: Path,
    ) {
        val (acceptedWait, infoMillis) =
            SampleAppProcess.start(sample, cdbHome).use { app ->
                app.awaitReady()
                val refusal = LongWaits.open(app).use(LongWaits::awaitFirstAnswer)
                check(errorOf(refusal) is AgentError.Timeout) { "The long waits never filled the slots: $refusal" }
                awaitAcceptedWait(app) to timeInfo(app)
            }

        assertTrue(acceptedWait is WaitOutcome.Found, "No slot freed up after the disconnects: $acceptedWait")
        assertTrue(infoMillis < PROMPT_ANSWER_MS, "Info took $infoMillis ms after the disconnects")
    }

    private fun awaitAcceptedWait(app: SampleAppProcess): WaitOutcome? {
        val presentLabel = waitFor(WaitCondition.Appears(byText("Increment")), WaitOptions(timeoutMs = SHORT_WAIT_MS))
        return awaitValue(WAIT_TIMEOUT_MS) { waitedOf(app.client.send(presentLabel)) }
    }

    private fun timeInfo(app: SampleAppProcess): Long {
        val startNanos = System.nanoTime()
        val info = app.client.send(Command.Info)
        val elapsedMillis = (System.nanoTime() - startNanos) / NANOS_PER_MILLI
        check(isInfo(info)) { "Info answered $info" }
        return elapsedMillis
    }

    private fun isInfo(result: ClientResult): Boolean {
        val outcome = (result as? ClientResult.Answered)?.outcome as? Response.Outcome.Success
        return outcome?.result is CommandResult.InfoResult
    }

    // Whichever of the three waits reaches the agent last is refused at once; the other two hold their slots until
    // the sockets close, so the first answer is the refusal. Each socket gets its own reader thread: on a shared pool
    // with fewer threads (two on a three-core machine), the readers of the held waits can block the refusal's.
    private class LongWaits(
        private val sockets: List<Socket>,
    ) : AutoCloseable {
        private val readers = Executors.newFixedThreadPool(sockets.size)

        fun awaitFirstAnswer(): ClientResult {
            val answers = sockets.map { socket -> CompletableFuture.supplyAsync({ readAnswer(socket) }, readers) }
            val firstAnswer = CompletableFuture.anyOf(*answers.toTypedArray())
            return firstAnswer.get(WAIT_TIMEOUT_MS, TimeUnit.MILLISECONDS) as ClientResult
        }

        override fun close() {
            sockets.forEach(Socket::close)
            readers.shutdownNow()
        }

        private fun readAnswer(socket: Socket): ClientResult {
            val line = socket.getInputStream().bufferedReader(StandardCharsets.UTF_8).readLine()
            return when (val decoded = ResponseCodec.decode(line.orEmpty())) {
                is DecodeResult.Decoded -> ClientResult.Answered(decoded.value.outcome)
                is DecodeResult.Rejected -> ClientResult.Unreachable(decoded.reason)
            }
        }

        companion object {
            fun open(app: SampleAppProcess): LongWaits {
                val wait = waitFor(WaitCondition.Appears(byText(NEVER_SHOWN)), WaitOptions(timeoutMs = LONG_WAIT_MS))
                val request = Request(REQUEST_ID, app.portFile.token, ProtocolVersion.CURRENT, wait)
                val line = (RequestCodec.encode(request) + "\n").toByteArray(StandardCharsets.UTF_8)
                val sockets = List(WAITS_SENT) { Socket(InetAddress.getLoopbackAddress(), app.portFile.port) }
                sockets.forEach { socket -> socket.getOutputStream().write(line) }
                return LongWaits(sockets)
            }
        }
    }
}
