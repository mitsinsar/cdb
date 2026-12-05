package com.mitsinsar.cdb.cli.mcp

import com.github.ajalt.clikt.core.CliktCommand
import com.github.ajalt.clikt.core.Context
import com.mitsinsar.cdb.cli.CliText
import com.mitsinsar.cdb.cli.cliVersion
import com.mitsinsar.cdb.cli.onShutdown
import com.mitsinsar.cdb.mcp.McpServer
import com.mitsinsar.cdb.mcp.McpSession
import com.mitsinsar.cdb.mcp.McpStreams
import com.mitsinsar.cdb.mcp.tools.cdb.cdbToolRegistry
import java.io.OutputStreamWriter
import java.io.PrintStream

private const val MCP_HOOK_THREAD = "cdb-mcp-finish"

internal class McpCommand(
    private val session: () -> McpToolsSession,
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
        val started = session()
        val server = McpServer(McpSession(cdbToolRegistry(started.tools), cliVersion(), AGENT_TIPS), streams)
        onShutdown(MCP_HOOK_THREAD) { started.recorder.close() }.use {
            try {
                server.run()
            } finally {
                started.recorder.close()
            }
        }
    }
}

// stdout carries only MCP messages, so anything else that prints to System.out while the server runs goes to stderr.
private fun takeOverStandardOutput(): PrintStream {
    val standardOutput = System.out
    System.setOut(System.err)
    return standardOutput
}
