package com.mitsinsar.cdb.agent.hooks

import com.mitsinsar.cdb.agent.edt.EDT_TIMEOUT_MS
import com.mitsinsar.cdb.agent.edt.EdtRunner
import com.mitsinsar.cdb.agent.wait.ComposeLoaderSearch
import com.mitsinsar.cdb.hooks.CdbHooks
import com.mitsinsar.cdb.hooks.Registration
import com.mitsinsar.cdb.protocol.json.JsonBoolean
import com.mitsinsar.cdb.protocol.json.JsonNumber
import com.mitsinsar.cdb.protocol.json.JsonString
import com.mitsinsar.cdb.protocol.request.Command
import com.mitsinsar.cdb.protocol.request.StateSelection
import com.mitsinsar.cdb.protocol.response.AgentError
import com.mitsinsar.cdb.protocol.response.AppState
import com.mitsinsar.cdb.protocol.response.CommandResult
import com.mitsinsar.cdb.protocol.response.MissingSubject
import com.mitsinsar.cdb.protocol.response.Response.Outcome
import com.mitsinsar.cdb.protocol.response.StateFailure
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Test
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicBoolean
import java.util.concurrent.atomic.AtomicLong

private const val SHORT_TIMEOUT_MS = 100L
private val READER_NANOS = TimeUnit.MILLISECONDS.toNanos(EDT_TIMEOUT_MS - 1_000L)
private const val UI_THREAD_TIMEOUT = "The app's UI thread did not answer within 5000 ms"

class StateCommandTest {
    private val registrations = mutableListOf<Registration>()

    @AfterEach
    fun closeRegistrations() {
        registrations.forEach(Registration::close)
    }

    private fun registerState(
        name: String,
        reader: () -> Any?,
    ) {
        registrations.add(CdbHooks.state(name, reader))
    }

    private fun read(
        selection: StateSelection,
        command: StateCommand = stateCommand(lookupInTestLoader()),
    ): Outcome = command.handle(Command.ReadState(selection), connectedClient)

    private fun states(
        vararg states: AppState,
        hasHooks: Boolean = true,
    ): Outcome = Outcome.Success(CommandResult.States(states.toList(), hasHooks))

    @Test
    fun `reads every state in registration order`() {
        registerState("counter") { 3 }
        registerState("dialogOpen") { false }

        val outcome = read(StateSelection.All)

        val expected =
            states(AppState.Read("counter", JsonNumber(3.0)), AppState.Read("dialogOpen", JsonBoolean(false)))
        assertEquals(expected, outcome)
    }

    @Test
    fun `reads one state by name`() {
        registerState("counter") { 3 }
        registerState("page") { "home" }

        val outcome = read(StateSelection.Named("page"))

        assertEquals(states(AppState.Read("page", JsonString("home"))), outcome)
    }

    @Test
    fun `answers not found with the closest state names`() {
        registerState("counter") { 3 }
        registerState("page") { "home" }

        val outcome = read(StateSelection.Named("countr"))

        val notFound = AgentError.NotFound(closest = listOf("counter", "page"), subject = MissingSubject.STATE)
        assertEquals(Outcome.Failure(notFound), outcome)
    }

    @Test
    fun `answers not found with no names when nothing is registered`() {
        val outcome = read(StateSelection.Named("countr"))

        assertEquals(
            Outcome.Failure(AgentError.NotFound(closest = emptyList(), subject = MissingSubject.STATE)),
            outcome,
        )
    }

    @Test
    fun `reports a reader that threw and still reads the others`() {
        registerState("broken") { throw IllegalStateException("broken on purpose") }
        registerState("counter") { 3 }

        val outcome = read(StateSelection.All)

        val threw = StateFailure.Threw("java.lang.IllegalStateException: broken on purpose")
        assertEquals(states(AppState.Failed("broken", threw), AppState.Read("counter", JsonNumber(3.0))), outcome)
    }

    @Test
    fun `cuts the exception text of a reader at the limit`() {
        val message = "x".repeat(MAX_EXCEPTION_TEXT_LENGTH)
        registerState("loud") { throw IllegalStateException(message) }

        val outcome = read(StateSelection.All)

        val cut = "java.lang.IllegalStateException: $message".take(MAX_EXCEPTION_TEXT_LENGTH) + EXCEPTION_TEXT_CUT_MARK
        assertEquals(states(AppState.Failed("loud", StateFailure.Threw(cut))), outcome)
    }

    @Test
    fun `reports the states after a timed-out reader as timed out without running them`() {
        val releaseReader = CountDownLatch(1)
        val hasLaterRun = AtomicBoolean(false)
        registerState("slow") { releaseReader.await(TEST_WAIT_MS, TimeUnit.MILLISECONDS) }
        registerState("later") { hasLaterRun.set(true) }
        val edtRunner = EdtRunner(SHORT_TIMEOUT_MS, System::nanoTime)
        val command = StateCommand(lookupInTestLoader(), edtRunner, System::nanoTime)

        val outcome = read(StateSelection.All, command)
        releaseReader.countDown()
        awaitEdtIdle()

        val timedOut = StateFailure.TimedOut(SHORT_TIMEOUT_MS)
        assertEquals(states(AppState.Failed("slow", timedOut), AppState.Failed("later", timedOut)), outcome)
        assertFalse(hasLaterRun.get())
    }

    @Test
    fun `reports the states not started before the command deadline as timed out without running them`() {
        val clock = AtomicLong(0L)
        val hasLastRun = AtomicBoolean(false)
        listOf("first", "second", "third").forEach { name -> registerState(name) { clock.addAndGet(READER_NANOS) } }
        registerState("last") { hasLastRun.set(true) }
        val command = StateCommand(lookupInTestLoader(), EdtRunner(EDT_TIMEOUT_MS, System::nanoTime), clock::get)

        val outcome = read(StateSelection.All, command) as Outcome.Success

        val states = (outcome.result as CommandResult.States).states
        val last = AppState.Failed("last", StateFailure.TimedOut(STATE_DEADLINE_MS))
        val expected = listOf(listOf("first", "second", "third", "last"), last)
        assertEquals(expected, listOf(states.map(AppState::name), states.last()))
        assertFalse(hasLastRun.get())
    }

    @Test
    fun `answers a timeout when the compose search timed out`() {
        val lookup = lookupWithoutHooks(ComposeLoaderSearch.UiThreadTimedOut(UI_THREAD_TIMEOUT))

        val outcome = read(StateSelection.All, stateCommand(lookup))

        assertEquals(Outcome.Failure(AgentError.Timeout(UI_THREAD_TIMEOUT)), outcome)
    }

    @Test
    fun `reports a state over the limits`() {
        registerState("huge") { List(STATE_LIMITS.maxValues) { index -> index } }

        val outcome = read(StateSelection.Named("huge"))

        assertEquals(states(AppState.Failed("huge", StateFailure.TooLarge(STATE_LIMITS.maxValues))), outcome)
    }

    @Test
    fun `answers an internal error when the bridge cannot be loaded`() {
        val lookup =
            AppHooksLookup(LoaderFailingWith(NoClassDefFoundError("com/mitsinsar/cdb/hooks/HookRegistry"))) {
                ComposeLoaderSearch.NotSeen
            }

        val outcome = read(StateSelection.All, stateCommand(lookup))

        val reason =
            "AgentBridge could not be loaded: java.lang.NoClassDefFoundError: com/mitsinsar/cdb/hooks/HookRegistry"
        assertEquals(Outcome.Failure(AgentError.Internal(reason)), outcome)
    }

    @Test
    fun `answers no hooks when cdb-hooks is absent`() {
        val lookup = lookupWithoutHooks(ComposeLoaderSearch.NotSeen)

        val outcome = read(StateSelection.All, stateCommand(lookup))

        assertEquals(states(hasHooks = false), outcome)
    }

    private fun stateCommand(lookup: AppHooksLookup): StateCommand =
        StateCommand(lookup, EdtRunner(EDT_TIMEOUT_MS, System::nanoTime), System::nanoTime)
}
