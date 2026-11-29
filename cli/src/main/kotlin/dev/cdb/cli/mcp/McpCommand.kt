package dev.cdb.cli.mcp

import com.github.ajalt.clikt.core.CliktCommand
import com.github.ajalt.clikt.core.Context
import dev.cdb.cli.CliText
import dev.cdb.cli.cliVersion
import dev.cdb.mcp.McpServer
import dev.cdb.mcp.McpSession
import dev.cdb.mcp.McpStreams
import dev.cdb.mcp.tools.cdb.CdbTools
import dev.cdb.mcp.tools.cdb.cdbToolRegistry
import java.io.OutputStreamWriter
import java.io.PrintStream

internal class McpCommand(
    private val tools: () -> CdbTools,
) : CliktCommand(name = "mcp") {
    override fun help(context: Context): String = CliText.MCP_HELP

    override fun helpEpilog(context: Context): String = CliText.MCP_EXAMPLE

    override fun run() {
        val protocolOutput = takeOverStandardOutput()
        val streams =
            McpStreams(
                System.`in`.bufferedReader(Charsets.UTF_8),
                OutputStreamWriter(protocolOutput, Charsets.UTF_8),
                System.err,
            )
        McpServer(McpSession(cdbToolRegistry(tools()), cliVersion()), streams).run()
    }
}

// stdout carries only MCP messages, so anything else that prints to System.out while the server runs goes to stderr.
private fun takeOverStandardOutput(): PrintStream {
    val standardOutput = System.out
    System.setOut(System.err)
    return standardOutput
}
