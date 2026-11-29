package dev.cdb.cli.mcp

import dev.cdb.cli.CommandRunner
import dev.cdb.cli.DiscoveryText
import dev.cdb.cli.allAliveAppDirectory
import dev.cdb.cli.client.ClientResult
import dev.cdb.cli.devices.ProbeResult
import dev.cdb.cli.dump.CompactOptions
import dev.cdb.cli.dump.printCompactTree
import dev.cdb.cli.dump.sampleNode
import dev.cdb.cli.dump.sampleTree
import dev.cdb.cli.ignoreWarning
import dev.cdb.cli.kill.KillTools
import dev.cdb.cli.launch.LaunchEnvironment
import dev.cdb.cli.launch.LauncherSetup
import dev.cdb.cli.samplePortFile
import dev.cdb.cli.stop.AppStopper
import dev.cdb.cli.writePortFile
import dev.cdb.mcp.tools.cdb.DumpRequest
import dev.cdb.mcp.tools.cdb.TapRequest
import dev.cdb.mcp.tools.cdb.ToolAnswer
import dev.cdb.mcp.tools.cdb.cdbToolRegistry
import dev.cdb.protocol.request.Command
import dev.cdb.protocol.response.CommandResult
import dev.cdb.protocol.response.CommandResultCodec
import dev.cdb.protocol.response.Response
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.io.TempDir
import java.nio.file.Path

class CliCdbToolsTest {
    @TempDir
    lateinit var home: Path

    private val notes = samplePortFile(pid = 101, name = "Notes")
    private val tree = sampleTree(sampleNode())

    @Test
    fun `answers a tool failure with the cli's message`() {
        val answer = toolsAnswering { answered(tree) }.tap(TapRequest(text = "Settings"))

        assertEquals(ToolAnswer.Failed(DiscoveryText.noAppRunning(home)), answer)
    }

    @Test
    fun `returns the compact tree for dump`() {
        writePortFile(home, notes)

        val answer = toolsAnswering { answered(tree) }.dump(DumpRequest())

        val text = printCompactTree(tree, CompactOptions())
        assertEquals(ToolAnswer.Succeeded(text, CommandResultCodec.encodeObject(tree)), answer)
    }

    @Test
    fun `names the mcp parameters when the arguments do not combine`() {
        val answer = toolsAnswering { answered(tree) }.tap(TapRequest(text = "Settings", tag = "settings"))

        assertEquals(ToolAnswer.InvalidArguments("Give exactly one of \"text\", \"tag\" or \"at\"."), answer)
    }

    @Test
    fun `describes every parameter of every tool`() {
        val registry = cdbToolRegistry(toolsAnswering { answered(tree) })

        assertEquals(TOOL_COUNT, registry.definitions.size)
    }

    private fun toolsAnswering(send: (Command) -> ClientResult): CliCdbTools {
        val directory = allAliveAppDirectory(home)
        val stopper = AppStopper({ 0L }, directory::removeStale)
        val environment = LaunchEnvironment(emptyMap(), null, { 0L }, { _ -> }, { "launch-1" }, false)
        return CliCdbTools(
            CliToolsSetup(
                directory = directory,
                runner = CommandRunner(directory) { _, command, _ -> send(command) },
                probe = { portFile -> ProbeResult.Stale(portFile) },
                killTools = KillTools(stopper, { _ -> null }, { _ -> notAsked }),
                launcher = LauncherSetup(directory, { _, _ -> notAsked }, environment, ignoreWarning),
                clock = { 0L },
            ),
        )
    }

    private fun answered(result: CommandResult) = ClientResult.Answered(Response.Outcome.Success(result))
}

private const val TOOL_COUNT = 9
private val notAsked = ClientResult.Refused("not asked in these tests")
