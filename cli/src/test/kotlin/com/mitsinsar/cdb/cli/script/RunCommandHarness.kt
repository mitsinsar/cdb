package com.mitsinsar.cdb.cli.script

import com.github.ajalt.clikt.core.CliktCommand
import com.github.ajalt.clikt.core.subcommands
import com.github.ajalt.clikt.testing.CliktCommandTestResult
import com.github.ajalt.clikt.testing.test
import com.mitsinsar.cdb.cli.CdbCommand
import com.mitsinsar.cdb.cli.gesture.NO_PROGRESS
import com.mitsinsar.cdb.cli.gesture.PointerGestureCommand
import com.mitsinsar.cdb.cli.gesture.TAP_KIND
import com.mitsinsar.cdb.cli.input.TypeCommand
import com.mitsinsar.cdb.cli.parseWithExitCodes
import com.mitsinsar.cdb.cli.step.FakeStepAgent
import com.mitsinsar.cdb.client.samplePortFile
import java.nio.file.Path

private const val STEP_DURATION_MS = 1_200L

internal val NOTES = samplePortFile(pid = 101, name = "Notes")
internal val MAIL = samplePortFile(pid = 202, name = "Mail")

internal class RunCommandHarness(
    home: Path,
    private val folder: Path,
) {
    val agent = FakeStepAgent(home)
    var environment = emptyMap<String, String>()
    private var nowMs = 0L

    fun script(
        name: String,
        vararg lines: String,
    ): String {
        val path = folder.resolve(name)
        path.toFile().writeText(lines.joinToString("\n", postfix = "\n"), Charsets.UTF_8)
        return path.toString()
    }

    fun run(
        script: String,
        vararg options: String,
    ): CliktCommandTestResult {
        val setup = RunSetup(::stepTree, ::advanceClock) { name -> environment[name] }
        val command = CdbCommand().subcommands(RunCommand(setup))
        return command.test(listOf("run", script) + options) { argv -> command.parseWithExitCodes(argv) }
    }

    private fun stepTree(): CliktCommand =
        CdbCommand().subcommands(
            PointerGestureCommand(agent.runner(), TAP_KIND, NO_PROGRESS),
            TypeCommand(agent.runner(), NO_PROGRESS),
            CrashingCommand(),
        )

    private fun advanceClock(): Long {
        val current = nowMs
        nowMs += STEP_DURATION_MS
        return current
    }
}

private class CrashingCommand : CliktCommand(name = "crash") {
    override fun run(): Unit = error("cdb crashed in this step")
}
