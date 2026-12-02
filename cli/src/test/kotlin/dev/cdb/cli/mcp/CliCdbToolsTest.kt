package dev.cdb.cli.mcp

import dev.cdb.cli.accessibility.AccessibilityPrinter
import dev.cdb.cli.accessibility.AccessibilityText
import dev.cdb.cli.accessibility.accessibilityReportOf
import dev.cdb.cli.accessibility.auditedTree
import dev.cdb.cli.accessibility.auditedWindow
import dev.cdb.cli.accessibility.unlabelledButton
import dev.cdb.cli.accessibility.unnamedLogo
import dev.cdb.cli.dump.CompactOptions
import dev.cdb.cli.dump.printCompactTree
import dev.cdb.cli.dump.sampleNode
import dev.cdb.cli.dump.sampleTree
import dev.cdb.cli.info.InfoJson
import dev.cdb.cli.info.InfoPrinter
import dev.cdb.cli.info.SAMPLE_REPORT
import dev.cdb.cli.info.processViewOf
import dev.cdb.client.connection.ClientResult
import dev.cdb.client.discovery.DiscoveryText
import dev.cdb.client.samplePortFile
import dev.cdb.client.writePortFile
import dev.cdb.mcp.tools.cdb.AccessibilityRequest
import dev.cdb.mcp.tools.cdb.CDB_TOOL_NAMES
import dev.cdb.mcp.tools.cdb.DumpRequest
import dev.cdb.mcp.tools.cdb.InfoRequest
import dev.cdb.mcp.tools.cdb.LaunchRequest
import dev.cdb.mcp.tools.cdb.TapRequest
import dev.cdb.mcp.tools.cdb.ToolAnswer
import dev.cdb.mcp.tools.cdb.cdbToolRegistry
import dev.cdb.protocol.request.COMMAND_PROCESS
import dev.cdb.protocol.request.Command
import dev.cdb.protocol.request.SLICE_ONE_COMMANDS
import dev.cdb.protocol.response.CommandResult
import dev.cdb.protocol.response.CommandResultCodec
import dev.cdb.protocol.response.Response
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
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
        val answer = cliToolsAnswering(home) { answered(tree) }.tap(TapRequest(text = "Settings"))

        assertEquals(ToolAnswer.Failed(DiscoveryText.noAppRunning(home)), answer)
    }

    @Test
    fun `returns the compact tree for dump`() {
        writePortFile(home, notes)

        val answer = cliToolsAnswering(home) { answered(tree) }.dump(DumpRequest())

        val text = printCompactTree(tree, CompactOptions())
        assertEquals(ToolAnswer.Succeeded(text, CommandResultCodec.encodeObject(tree)), answer)
    }

    @Test
    fun `names the mcp parameters when the arguments do not combine`() {
        val answer = cliToolsAnswering(home) { answered(tree) }.tap(TapRequest(text = "Settings", tag = "settings"))

        assertEquals(ToolAnswer.InvalidArguments("Give exactly one of \"text\", \"tag\", \"at\" or \"mark\"."), answer)
    }

    @Test
    fun `refuses an invalid locale with the cli text`() {
        val tools = cliToolsAnswering(home) { answered(tree) }

        val answer = tools.launch(LaunchRequest(jar = "app.jar", locale = "german"))

        val expected = "\"locale\" needs a language tag such as de-DE or pt-BR, not \"german\"."
        assertEquals(ToolAnswer.InvalidArguments(expected), answer)
    }

    @Test
    fun `describes every parameter of every tool`() {
        val registry = cdbToolRegistry(cliToolsAnswering(home) { answered(tree) })

        assertEquals(CDB_TOOL_NAMES, registry.definitions.map { definition -> definition.name })
    }

    @Test
    fun `answers the accessibility report as text and structured content`() {
        writePortFile(home, notes)
        val audited = auditedTree(auditedWindow(0, "Main", unnamedLogo)).copy(isComplete = false)

        val answer = cliToolsAnswering(home) { answered(audited) }.accessibility(AccessibilityRequest())

        val report = accessibilityReportOf(audited)
        val text = AccessibilityPrinter.text(report, "Notes (pid 101)") + "\n" + AccessibilityText.PARTIAL_TREE
        assertEquals(ToolAnswer.Succeeded(text, AccessibilityPrinter.json(report)), answer)
    }

    @Test
    fun `answers succeeded when a control has no label`() {
        writePortFile(home, notes)
        val audited = auditedTree(auditedWindow(0, "Main", unlabelledButton))

        val answer = cliToolsAnswering(home) { answered(audited) }.accessibility(AccessibilityRequest())

        assertTrue(answer is ToolAnswer.Succeeded, "Answer: $answer")
    }

    @Test
    fun `answers the no window note as a warning when no window is showing`() {
        writePortFile(home, notes)
        val empty = auditedTree()

        val answer = cliToolsAnswering(home) { answered(empty) }.accessibility(AccessibilityRequest())

        val json = AccessibilityPrinter.json(accessibilityReportOf(empty))
        assertEquals(ToolAnswer.Succeeded("No window of Notes (pid 101) is showing.", json), answer)
    }

    @Test
    fun `answers failed when no app is running`() {
        val answer = cliToolsAnswering(home) { answered(tree) }.accessibility(AccessibilityRequest())

        assertEquals(ToolAnswer.Failed(DiscoveryText.noAppRunning(home)), answer)
    }

    @Test
    fun `answers info as text and structured content`() {
        writePortFile(home, notes)

        val answer = cliToolsAnswering(home, send = ::answerProcess).info(InfoRequest())

        val view = processViewOf(notes, SAMPLE_REPORT)
        assertEquals(ToolAnswer.Succeeded(InfoPrinter.text(view), InfoJson.json(view)), answer)
    }

    @Test
    fun `asks the agent for threads when the info tool asks for them`() {
        writePortFile(home, notes)
        val sent = mutableListOf<Command>()

        val tools = cliToolsAnswering(home) { command -> answerProcess(command).also { sent += command } }

        tools.info(InfoRequest(threads = true))

        assertEquals(listOf(Command.ProcessInfo(withThreads = true)), sent.filterIsInstance<Command.ProcessInfo>())
    }

    @Test
    fun `answers failed when no app is running for info`() {
        val answer = cliToolsAnswering(home, send = ::answerProcess).info(InfoRequest())

        assertEquals(ToolAnswer.Failed(DiscoveryText.noAppRunning(home)), answer)
    }

    private fun answerProcess(command: Command): ClientResult =
        when (command) {
            Command.Info -> answered(CommandResult.InfoResult("0.1.0", 1, SLICE_ONE_COMMANDS + COMMAND_PROCESS))
            else -> answered(SAMPLE_REPORT)
        }

    private fun answered(result: CommandResult) = ClientResult.Answered(Response.Outcome.Success(result))
}
