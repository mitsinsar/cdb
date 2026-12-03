package com.mitsinsar.cdb.cli.launch.bundle

import com.mitsinsar.cdb.cli.CommandFailure
import com.mitsinsar.cdb.cli.ExitCode
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test
import java.io.InputStream
import java.io.OutputStream
import java.nio.file.Path
import java.util.stream.Stream

private const val LAUNCHER_PID = 4812L
private const val DEADLINE_MS = 1_000L

class OwnRuntimeAgentLoaderTest {
    private var nowMs = 0L
    private val request = AgentRequest(Path.of("/opt/cdb/cdb-agent.jar"), "{}", "My App")
    private val notReady = CommandFailure(ExitCode.NO_APP, "not ready")

    @Test
    fun `loads the agent into the launcher's own jvm`() {
        val attach = FakeLaunchedJvmAttach(listOf(setOf(LAUNCHER_PID)))

        val load = loaderOf(attach).load(FakeLauncher(), request, DEADLINE_MS)

        assertEquals(OwnRuntimeLoad.Loaded(LAUNCHER_PID), load)
        assertEquals(listOf(LAUNCHER_PID), attach.loadedPids)
    }

    @Test
    fun `loads the agent into a child jvm when the launcher is not one`() {
        val childPid = ProcessHandle.current().pid()
        val attach = FakeLaunchedJvmAttach(listOf(setOf(childPid)))

        val load = loaderOf(attach).load(FakeLauncher(child = ProcessHandle.current()), request, DEADLINE_MS)

        assertEquals(OwnRuntimeLoad.Loaded(childPid), load)
    }

    @Test
    fun `waits for the jvm to show in the attach listing`() {
        val attach = FakeLaunchedJvmAttach(listOf(emptySet(), emptySet(), setOf(LAUNCHER_PID)))

        val load = loaderOf(attach).load(FakeLauncher(), request, DEADLINE_MS)

        assertEquals(OwnRuntimeLoad.Loaded(LAUNCHER_PID), load)
    }

    @Test
    fun `reports no jvm when none shows before the deadline`() {
        val load = loaderOf(FakeLaunchedJvmAttach(listOf(emptySet()))).load(FakeLauncher(), request, DEADLINE_MS)

        assertEquals(OwnRuntimeLoad.NoJvmInTime, load)
    }

    @Test
    fun `reports the launcher's exit when it exits before a jvm shows`() {
        val load = loaderOf(FakeLaunchedJvmAttach(listOf(emptySet()))).load(FakeLauncher(exitCode = 1), request, 0)

        assertEquals(OwnRuntimeLoad.LauncherExited(1), load)
    }

    @Test
    fun `retries the load while the jvm is not ready`() {
        val attempts = listOf(AgentLoadAttempt.NotReady(notReady), AgentLoadAttempt.Loaded)
        val attach = FakeLaunchedJvmAttach(listOf(setOf(LAUNCHER_PID)), attempts)

        val load = loaderOf(attach).load(FakeLauncher(), request, DEADLINE_MS)

        assertEquals(OwnRuntimeLoad.Loaded(LAUNCHER_PID), load)
        assertEquals(2, attach.loadedPids.size)
    }

    @Test
    fun `gives up with the last failure when the jvm stays not ready`() {
        val attach = FakeLaunchedJvmAttach(listOf(setOf(LAUNCHER_PID)), listOf(AgentLoadAttempt.NotReady(notReady)))

        val load = loaderOf(attach).load(FakeLauncher(), request, DEADLINE_MS)

        assertEquals(OwnRuntimeLoad.Failed(notReady), load)
    }

    @Test
    fun `says the runtime has no java instrument when the load finds none`() {
        val attach = FakeLaunchedJvmAttach(listOf(setOf(LAUNCHER_PID)), listOf(AgentLoadAttempt.NoInstrument))

        val load = loaderOf(attach).load(FakeLauncher(), request, DEADLINE_MS)

        val failure = CommandFailure(ExitCode.BAD_USAGE, OwnRuntimeText.noInstrument("My App", "--own-runtime"))
        assertEquals(OwnRuntimeLoad.Failed(failure), load)
    }

    @Test
    fun `passes on a runtime without attach`() {
        val failure = CommandFailure(ExitCode.NO_APP, "no jdk.attach")
        val attach = FakeLaunchedJvmAttach(listOf(setOf(LAUNCHER_PID)), unavailable = failure)

        val load = loaderOf(attach).load(FakeLauncher(), request, DEADLINE_MS)

        assertEquals(OwnRuntimeLoad.Failed(failure), load)
    }

    private fun loaderOf(attach: LaunchedJvmAttach): OwnRuntimeAgentLoader =
        OwnRuntimeAgentLoader(attach, { nowMs }) { millis -> nowMs += millis }
}

private class FakeLaunchedJvmAttach(
    private val listings: List<Set<Long>>,
    private val attempts: List<AgentLoadAttempt> = listOf(AgentLoadAttempt.Loaded),
    private val unavailable: CommandFailure? = null,
) : LaunchedJvmAttach {
    val loadedPids: MutableList<Long> = mutableListOf()
    private var listingCount = 0

    override fun listJvmPids(): JvmPids {
        if (unavailable != null) return JvmPids.Unavailable(unavailable)
        val listing = listings[minOf(listingCount, listings.lastIndex)]
        listingCount++
        return JvmPids.Listed(listing)
    }

    override fun loadAgent(
        pid: Long,
        request: AgentRequest,
        timeoutMs: Long,
    ): AgentLoadAttempt {
        loadedPids += pid
        return attempts[minOf(loadedPids.lastIndex, attempts.lastIndex)]
    }
}

private class FakeLauncher(
    private val child: ProcessHandle? = null,
    private val exitCode: Int? = null,
) : Process() {
    override fun pid(): Long = LAUNCHER_PID

    override fun descendants(): Stream<ProcessHandle> = Stream.ofNullable(child)

    override fun isAlive(): Boolean = exitCode == null

    override fun exitValue(): Int = exitCode ?: throw IllegalThreadStateException("still running")

    override fun getOutputStream(): OutputStream = OutputStream.nullOutputStream()

    override fun getInputStream(): InputStream = InputStream.nullInputStream()

    override fun getErrorStream(): InputStream = InputStream.nullInputStream()

    override fun waitFor(): Int = exitCode ?: 0

    override fun destroy() = Unit
}
