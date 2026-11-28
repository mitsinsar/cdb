package dev.cdb.agent

import dev.cdb.agent.discovery.PortFileWriter
import dev.cdb.agent.info.InfoCommand
import dev.cdb.agent.server.AgentServer
import dev.cdb.agent.server.ConnectionHandler
import dev.cdb.agent.server.RequestDispatcher
import dev.cdb.agent.server.TokenGenerator
import dev.cdb.protocol.ProtocolVersion
import dev.cdb.protocol.discovery.PortFile
import dev.cdb.protocol.request.Command
import java.time.Instant

internal object AgentStarter {
    fun start(readConfig: () -> AgentConfig) {
        runCatching { serve(readConfig()) }
            .onFailure { error -> System.err.println("cdb: agent not started: $error") }
    }

    private fun serve(config: AgentConfig) {
        val token = TokenGenerator.generate()
        val dispatcher = RequestDispatcher(token, mapOf(Command.Info::class to InfoCommand(config.agentVersion)))
        val server = AgentServer.bind(ConnectionHandler(dispatcher))
        runCatching {
            publishAndAccept(
                PortFileWriter(config.cdbHome),
                portFileFor(config, server.port, token),
                server,
            )
        }.onFailure { server.close() }
            .getOrThrow()
    }

    private fun publishAndAccept(
        writer: PortFileWriter,
        portFile: PortFile,
        server: AgentServer,
    ) {
        val portFilePath = writer.pathFor(portFile.pid)
        writer.deleteOnExit(portFilePath)
        runCatching {
            writer.write(portFile)
            server.startAccepting()
        }.onFailure { writer.delete(portFilePath) }
            .getOrThrow()
    }

    private fun portFileFor(
        config: AgentConfig,
        port: Int,
        token: String,
    ): PortFile =
        PortFile(
            pid = ProcessHandle.current().pid(),
            port = port,
            token = token,
            name = config.appName,
            agentVersion = config.agentVersion,
            protocolVersion = ProtocolVersion.CURRENT,
            startedAt = Instant.now().toString(),
        )
}
