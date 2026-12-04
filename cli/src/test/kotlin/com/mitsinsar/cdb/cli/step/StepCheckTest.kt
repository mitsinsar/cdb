package com.mitsinsar.cdb.cli.step

import com.github.ajalt.clikt.core.BadParameterValue
import com.github.ajalt.clikt.core.CliktCommand
import com.github.ajalt.clikt.core.CliktError
import com.github.ajalt.clikt.core.MissingArgument
import com.github.ajalt.clikt.core.NoSuchOption
import com.github.ajalt.clikt.core.NoSuchSubcommand
import com.github.ajalt.clikt.core.PrintHelpMessage
import com.github.ajalt.clikt.core.subcommands
import com.github.ajalt.clikt.testing.test
import com.mitsinsar.cdb.cli.CLI_FLAG_NAMES
import com.mitsinsar.cdb.cli.CdbCommand
import com.mitsinsar.cdb.cli.CommandRunner
import com.mitsinsar.cdb.cli.RunnerSetup
import com.mitsinsar.cdb.cli.cdbCommand
import com.mitsinsar.cdb.cli.gesture.NO_PROGRESS
import com.mitsinsar.cdb.cli.gesture.PointerGestureCommand
import com.mitsinsar.cdb.cli.gesture.TAP_KIND
import com.mitsinsar.cdb.cli.input.TypeCommand
import com.mitsinsar.cdb.cli.marks.MemoryMarkStore
import com.mitsinsar.cdb.cli.parseWithExitCodes
import com.mitsinsar.cdb.client.allAliveAppDirectory
import com.mitsinsar.cdb.client.connection.ClientResult
import com.mitsinsar.cdb.client.samplePortFile
import com.mitsinsar.cdb.client.writePortFile
import com.mitsinsar.cdb.protocol.request.Command
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertInstanceOf
import org.junit.jupiter.api.Assertions.fail
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.io.TempDir
import java.nio.file.Path

private class NeverRunCommand(
    name: String,
) : CliktCommand(name = name) {
    override fun run() {
        fail<Unit>("$commandName ran during a check")
    }
}

class StepCheckTest {
    @TempDir
    lateinit var home: Path

    private val sent = mutableListOf<Command>()

    @Test
    fun `accepts a valid step`() {
        val result = check("tap", "Save")

        assertEquals(StepCheckResult.Valid("tap"), result)
    }

    @Test
    fun `accepts root options before the command`() {
        val result = check("-a", "Demo", "--json", "wait", "Sign in", "--timeout", "15s")

        assertEquals(StepCheckResult.Valid("wait"), result)
    }

    @Test
    fun `names the command of a valid step`() {
        val result = check("clipboard", "set", "secret")

        assertEquals(StepCheckResult.Valid("clipboard"), result)
    }

    @Test
    fun `accepts a help step`() {
        val result = check("key", "--help")

        assertEquals(StepCheckResult.Valid("key"), result)
    }

    @Test
    fun `refuses run shell and mcp as steps`() {
        val results = listOf("run", "shell", "mcp").map { name -> checkWithScriptCommands(name, "--bogus") }

        val expected = listOf("run", "shell", "mcp").map { name -> StepCheckResult.NotAStep(name) }
        assertEquals(expected, results)
    }

    @Test
    fun `refuses inspect as a step`() {
        val result = check("inspect", "--no-open")

        assertEquals(StepCheckResult.NotAStep("inspect"), result)
    }

    @Test
    fun `tells a launch that stays attached apart from a valid step`() {
        val results = listOf(check("launch", "--jar", "demo.jar", "--attach"), check("launch", "--jar", "demo.jar"))

        assertEquals(listOf(StepCheckResult.Attaching("launch"), StepCheckResult.Valid("launch")), results)
    }

    @Test
    fun `reports an unknown command`() {
        val result = check("tapp")

        assertInstanceOf(NoSuchSubcommand::class.java, unusableError(result))
    }

    @Test
    fun `reports an error as the cli prints it`() {
        val lines =
            listOf(
                listOf("tapp", "Save"),
                listOf("tap", "--att", "1,2"),
                listOf("wait", "X", "--timeout", "abc"),
                listOf("tap", "--bogus", "Settings", "extra"),
            )

        val reported = lines.map { words -> formattedError(check(*words.toTypedArray())) }

        assertEquals(lines.map(::cliStderr), reported)
    }

    @Test
    fun `keeps typed text out of the check errors of commands that hide it`() {
        val lines =
            listOf(
                listOf("type", "my", "secret", "pass"),
                listOf("clipboard", "set", "top", "secret"),
                listOf("paste", "--bogus", "secret"),
            )

        val reported = lines.map { words -> formattedError(check(*words.toTypedArray())) }

        reported.forEach { text -> assertFalse(text.contains("secret"), text) }
    }

    @Test
    fun `reports an unknown option`() {
        val result = check("tap", "--att", "1,2")

        assertInstanceOf(NoSuchOption::class.java, unusableError(result))
    }

    @Test
    fun `reports a value that does not convert`() {
        val result = check("wait", "X", "--timeout", "abc")

        assertInstanceOf(BadParameterValue::class.java, unusableError(result))
    }

    @Test
    fun `reports a missing argument`() {
        val result = check("key")

        assertInstanceOf(MissingArgument::class.java, unusableError(result))
    }

    @Test
    fun `reports a command group without its subcommand`() {
        val result = check("window")

        assertInstanceOf(PrintHelpMessage::class.java, unusableError(result))
    }

    @Test
    fun `accepts a tap without a target because the command checks that only when it runs`() {
        val result = check("tap")

        assertEquals(StepCheckResult.Valid("tap"), result)
    }

    @Test
    fun `reports an exception that is not a usage error instead of throwing it`() {
        val stepCheck = StepCheck { CdbCommand().subcommands(BrokenValidatorCommand()) }

        val result = stepCheck.check(listOf("broken", "--count", "3"))

        val broken = assertInstanceOf(StepCheckResult.Broken::class.java, result)
        assertEquals("the validator broke on 3", broken.error.message)
    }

    @Test
    fun `sends nothing while checking`() {
        writePortFile(home, samplePortFile(pid = 101, name = "Notes"))
        val stepCheck =
            StepCheck { CdbCommand().subcommands(PointerGestureCommand(recordingRunner(), TAP_KIND, NO_PROGRESS)) }

        val result = stepCheck.check(listOf("tap", "Save"))

        assertEquals(StepCheckResult.Valid("tap"), result)
        assertEquals(emptyList<Command>(), sent)
    }

    @Test
    fun `runs no command while checking`() {
        val stepCheck =
            StepCheck { CdbCommand().subcommands(TypeCommand(recordingRunner(), NO_PROGRESS), NeverRunCommand("quit")) }

        val results = listOf(listOf("type", "secret"), listOf("quit")).map(stepCheck::check)

        assertEquals(listOf(StepCheckResult.Valid("type"), StepCheckResult.Valid("quit")), results)
    }

    private fun check(vararg words: String): StepCheckResult =
        StepCheck { cdbCommand(allAliveAppDirectory(home)) }.check(words.toList())

    private fun checkWithScriptCommands(vararg words: String): StepCheckResult =
        StepCheck {
            cdbCommand(allAliveAppDirectory(home)).subcommands(NeverRunCommand("run"), NeverRunCommand("shell"))
        }.check(words.toList())

    private fun formattedError(result: StepCheckResult): String {
        val unusable = assertInstanceOf(StepCheckResult.Unusable::class.java, result)
        return unusable.tree.getFormattedHelp(unusable.error) + "\n"
    }

    private fun cliStderr(words: List<String>): String {
        val tree = cdbCommand(allAliveAppDirectory(home))
        return tree.test(words) { argv -> tree.parseWithExitCodes(argv) }.stderr
    }

    private fun unusableError(result: StepCheckResult): CliktError =
        assertInstanceOf(StepCheckResult.Unusable::class.java, result).error

    private fun recordingRunner(): CommandRunner =
        CommandRunner(RunnerSetup(allAliveAppDirectory(home), CLI_FLAG_NAMES, MemoryMarkStore())) { _, command, _ ->
            sent += command
            ClientResult.Refused("check sent a command")
        }
}
