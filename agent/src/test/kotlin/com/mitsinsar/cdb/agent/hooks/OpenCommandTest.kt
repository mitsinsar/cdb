package com.mitsinsar.cdb.agent.hooks

import com.mitsinsar.cdb.agent.edt.EDT_TIMEOUT_MS
import com.mitsinsar.cdb.agent.edt.EdtRunner
import com.mitsinsar.cdb.agent.input.RecompositionWait
import com.mitsinsar.cdb.agent.wait.RecomposerRead
import com.mitsinsar.cdb.agent.wait.RecomposerReading
import com.mitsinsar.cdb.hooks.CdbHooks
import com.mitsinsar.cdb.hooks.Registration
import com.mitsinsar.cdb.protocol.request.Command
import com.mitsinsar.cdb.protocol.request.OpenTarget
import com.mitsinsar.cdb.protocol.response.AgentError
import com.mitsinsar.cdb.protocol.response.CommandResult
import com.mitsinsar.cdb.protocol.response.FailedHook
import com.mitsinsar.cdb.protocol.response.MissingSubject
import com.mitsinsar.cdb.protocol.response.Response.Outcome
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertThrows
import java.net.URI
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit

private const val SHORT_TIMEOUT_MS = 100L
private const val LINK = "cdbsample://dialog"

class OpenCommandTest {
    private val registrations = mutableListOf<Registration>()
    private var recomposerReads = 0

    private val countingRecompositionWait =
        RecompositionWait(
            { RecomposerRead.Read(RecomposerReading(changeCount = (recomposerReads++).toLong(), isIdle = true)) },
            System::nanoTime,
        ) { }

    @AfterEach
    fun closeRegistrations() {
        registrations.forEach(Registration::close)
    }

    private fun open(
        target: OpenTarget,
        timeoutMs: Long = EDT_TIMEOUT_MS,
    ): Outcome {
        val command =
            OpenCommand(lookupInTestLoader(), EdtRunner(timeoutMs, System::nanoTime), countingRecompositionWait)
        return command.handle(Command.Open(target), connectedClient)
    }

    private fun route(
        name: String,
        vararg parameters: Pair<String, String>,
    ): OpenTarget = OpenTarget.Route(name, linkedMapOf(*parameters))

    @Test
    fun `runs the route's handler with its parameters in order`() {
        val received = mutableListOf<List<Pair<String, String>>>()
        registrations.add(CdbHooks.route("settings") { parameters -> received.add(parameters.toList()) })

        val outcome = open(route("settings", "tab" to "privacy", "mode" to "dark"))

        assertEquals(Outcome.Success(CommandResult.Opened), outcome)
        assertEquals(listOf(listOf("tab" to "privacy", "mode" to "dark")), received)
    }

    @Test
    fun `runs the link handler with the link`() {
        val received = mutableListOf<URI>()
        registrations.add(CdbHooks.links { link -> received.add(link) })

        val outcome = open(OpenTarget.Link(LINK))

        assertEquals(Outcome.Success(CommandResult.Opened), outcome)
        assertEquals(listOf(URI(LINK)), received)
    }

    @Test
    fun `answers not found with the closest routes`() {
        registrations.add(CdbHooks.route("settings") { })
        registrations.add(CdbHooks.route("dialog") { })

        val outcome = open(route("setings"))

        val notFound = AgentError.NotFound(closest = listOf("settings", "dialog"), subject = MissingSubject.ROUTE)
        assertEquals(Outcome.Failure(notFound), outcome)
    }

    @Test
    fun `answers not found for a link without a link handler`() {
        val outcome = open(OpenTarget.Link(LINK))

        val notFound = AgentError.NotFound(closest = emptyList(), subject = MissingSubject.LINK_HANDLER)
        assertEquals(Outcome.Failure(notFound), outcome)
    }

    @Test
    fun `answers hook failed when the handler threw`() {
        registrations.add(CdbHooks.route("broken") { throw IllegalStateException("broken on purpose") })

        val outcome = open(route("broken"))

        val failed =
            AgentError.HookFailed(
                FailedHook.Route("broken"),
                "java.lang.IllegalStateException: broken on purpose",
            )
        assertEquals(Outcome.Failure(failed), outcome)
    }

    @Test
    fun `cuts the exception text of a handler at the limit`() {
        val message = "x".repeat(MAX_EXCEPTION_TEXT_LENGTH)
        registrations.add(CdbHooks.route("loud") { throw IllegalStateException(message) })

        val outcome = open(route("loud"))

        val cut = "java.lang.IllegalStateException: $message".take(MAX_EXCEPTION_TEXT_LENGTH) + EXCEPTION_TEXT_CUT_MARK
        assertEquals(Outcome.Failure(AgentError.HookFailed(FailedHook.Route("loud"), cut)), outcome)
    }

    @Test
    fun `answers hook failed naming the link when the link handler threw`() {
        registrations.add(CdbHooks.links { throw IllegalStateException("no account") })

        val outcome = open(OpenTarget.Link(LINK))

        val failed = AgentError.HookFailed(FailedHook.Link(LINK), "java.lang.IllegalStateException: no account")
        assertEquals(Outcome.Failure(failed), outcome)
    }

    @Test
    fun `answers a timeout when the handler is too slow`() {
        val releaseHandler = CountDownLatch(1)
        registrations.add(CdbHooks.route("slow") { releaseHandler.await(TEST_WAIT_MS, TimeUnit.MILLISECONDS) })

        val outcome = open(route("slow"), SHORT_TIMEOUT_MS)
        releaseHandler.countDown()
        awaitEdtIdle()

        val timeoutMessage = EdtRunner(SHORT_TIMEOUT_MS, System::nanoTime).timeoutMessage
        assertEquals(Outcome.Failure(AgentError.Timeout(timeoutMessage)), outcome)
    }

    @Test
    fun `does not wait for recomposition after a timed-out handler`() {
        val releaseHandler = CountDownLatch(1)
        registrations.add(CdbHooks.route("slow") { releaseHandler.await(TEST_WAIT_MS, TimeUnit.MILLISECONDS) })

        open(route("slow"), SHORT_TIMEOUT_MS)
        releaseHandler.countDown()
        awaitEdtIdle()

        assertEquals(1, recomposerReads)
    }

    @Test
    fun `waits for recomposition after the handler ran`() {
        registrations.add(CdbHooks.route("dialog") { })

        open(route("dialog"))

        assertEquals(2, recomposerReads)
    }

    @Test
    fun `answers bad request for a link that is not a uri`() {
        registrations.add(CdbHooks.links { })

        val outcome = open(OpenTarget.Link("cdbsample:// dialog"))

        val badRequest = AgentError.BadRequest("cdbsample:// dialog is not a link: Illegal character in authority")
        assertEquals(Outcome.Failure(badRequest), outcome)
    }

    @Test
    fun `passes parameters the handler cannot change`() {
        val received = mutableListOf<Map<String, String>>()
        registrations.add(CdbHooks.route("settings") { parameters -> received.add(parameters) })

        open(route("settings", "tab" to "privacy"))

        assertThrows<UnsupportedOperationException> { (received.single() as MutableMap<String, String>)["tab"] = "x" }
    }
}
