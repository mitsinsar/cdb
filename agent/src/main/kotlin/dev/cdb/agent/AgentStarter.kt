package dev.cdb.agent

import dev.cdb.agent.discovery.PortFileWriter
import dev.cdb.agent.edt.EDT_TIMEOUT_MS
import dev.cdb.agent.edt.EdtRunner
import dev.cdb.agent.info.InfoCommand
import dev.cdb.agent.input.ClickSender
import dev.cdb.agent.input.TapCommand
import dev.cdb.agent.input.TapPlanner
import dev.cdb.agent.screenshot.CaptureStep
import dev.cdb.agent.screenshot.PaintCapture
import dev.cdb.agent.screenshot.ScreenCapture
import dev.cdb.agent.screenshot.ScreenshotCommand
import dev.cdb.agent.screenshot.SkikoSnapshotCapture
import dev.cdb.agent.server.AgentServer
import dev.cdb.agent.server.CommandHandler
import dev.cdb.agent.server.ConnectionHandler
import dev.cdb.agent.server.RequestDispatcher
import dev.cdb.agent.server.TokenGenerator
import dev.cdb.agent.tree.AccessibilityTreeReader
import dev.cdb.agent.tree.DumpCommand
import dev.cdb.agent.tree.TestTagReader
import dev.cdb.protocol.ProtocolVersion
import dev.cdb.protocol.discovery.PortFile
import dev.cdb.protocol.request.Command
import dev.cdb.protocol.response.CaptureMethod
import java.awt.Toolkit
import java.time.Instant
import kotlin.reflect.KClass

internal object AgentStarter {
    fun start(readConfig: () -> AgentConfig) {
        runCatching { serve(readConfig()) }
            .onFailure { error -> System.err.println("cdb: agent not started: $error") }
    }

    private fun serve(config: AgentConfig) {
        val token = TokenGenerator.generate()
        val dispatcher = RequestDispatcher(token, commandHandlers(config))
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

    private fun commandHandlers(config: AgentConfig): Map<KClass<out Command>, CommandHandler> {
        val edtRunner = EdtRunner(EDT_TIMEOUT_MS, System::nanoTime)
        val treeReader = AccessibilityTreeReader(TestTagReader { null }, System::nanoTime)
        val clickSender = ClickSender { Toolkit.getDefaultToolkit().systemEventQueue }
        return mapOf(
            Command.Info::class to InfoCommand(config.agentVersion, edtRunner),
            Command.Dump::class to DumpCommand(edtRunner, treeReader),
            Command.Tap::class to TapCommand(edtRunner, TapPlanner(treeReader), clickSender),
            Command.Screenshot::class to ScreenshotCommand(edtRunner, captureSteps()),
        )
    }

    private fun captureSteps(): List<CaptureStep> =
        listOf(
            CaptureStep(CaptureMethod.SKIKO_SNAPSHOT, SkikoSnapshotCapture()),
            CaptureStep(CaptureMethod.PAINT, PaintCapture()),
            CaptureStep(CaptureMethod.SCREEN_CAPTURE, ScreenCapture()),
        )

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
