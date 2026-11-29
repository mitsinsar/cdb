package dev.cdb.agent

import dev.cdb.agent.discovery.PortFileWriter
import dev.cdb.agent.edt.EDT_TIMEOUT_MS
import dev.cdb.agent.edt.EdtRunner
import dev.cdb.agent.info.InfoCommand
import dev.cdb.agent.input.ClickSender
import dev.cdb.agent.input.FocusOwner
import dev.cdb.agent.input.KeyCommand
import dev.cdb.agent.input.KeySender
import dev.cdb.agent.input.KeySteps
import dev.cdb.agent.input.OS_NAME_PROPERTY
import dev.cdb.agent.input.RecompositionWait
import dev.cdb.agent.input.SettledClick
import dev.cdb.agent.input.TapCommand
import dev.cdb.agent.input.TapPlanner
import dev.cdb.agent.input.TargetClicker
import dev.cdb.agent.input.TypeCommand
import dev.cdb.agent.input.dispatchToComponent
import dev.cdb.agent.input.selectAllChord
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
import dev.cdb.agent.startup.AwtEventQueueThreadCheck
import dev.cdb.agent.startup.UiStartGate
import dev.cdb.agent.startup.emptyTreeBeforeUiStart
import dev.cdb.agent.startup.infoBeforeUiStart
import dev.cdb.agent.startup.noWindowBeforeUiStart
import dev.cdb.agent.tree.AccessibilityTreeReader
import dev.cdb.agent.tree.ComposeSemanticsReader
import dev.cdb.agent.tree.DumpCommand
import dev.cdb.agent.tree.TreeReader
import dev.cdb.agent.wait.ComposeRecomposers
import dev.cdb.agent.wait.ComposeWindowClassLoader
import dev.cdb.agent.wait.EdtWaitWindowReader
import dev.cdb.agent.wait.MAX_CONCURRENT_WAITS
import dev.cdb.agent.wait.WaitCheckers
import dev.cdb.agent.wait.WaitClock
import dev.cdb.agent.wait.WaitCommand
import dev.cdb.agent.wait.WaitLoop
import dev.cdb.agent.wait.WaitSlots
import dev.cdb.agent.wait.WaitSources
import dev.cdb.protocol.ProtocolVersion
import dev.cdb.protocol.discovery.PortFile
import dev.cdb.protocol.request.COMMAND_DUMP
import dev.cdb.protocol.request.COMMAND_INFO
import dev.cdb.protocol.request.COMMAND_KEY
import dev.cdb.protocol.request.COMMAND_SCREENSHOT
import dev.cdb.protocol.request.COMMAND_TAP
import dev.cdb.protocol.request.COMMAND_TYPE
import dev.cdb.protocol.request.COMMAND_WAIT
import dev.cdb.protocol.response.CaptureMethod
import java.awt.Toolkit
import java.time.Instant
import java.util.concurrent.TimeUnit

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

    private fun commandHandlers(config: AgentConfig): Map<String, CommandHandler> {
        val gate = UiStartGate(AwtEventQueueThreadCheck)
        val edtRunner = EdtRunner(EDT_TIMEOUT_MS, System::nanoTime)
        val windowHandlers = windowCommandHandlers(gate, edtRunner)
        val commands = listOf(COMMAND_INFO) + windowHandlers.keys
        val infoHandler =
            gate.guard(infoBeforeUiStart(config.agentVersion, commands)) {
                InfoCommand(config.agentVersion, commands, edtRunner)
            }
        return mapOf(COMMAND_INFO to infoHandler) + windowHandlers
    }

    private fun windowCommandHandlers(
        gate: UiStartGate,
        edtRunner: EdtRunner,
    ): Map<String, CommandHandler> {
        val treeReader = lazy { AccessibilityTreeReader(ComposeSemanticsReader(), System::nanoTime) }
        val clickSender = lazy { ClickSender { Toolkit.getDefaultToolkit().systemEventQueue } }
        val recompositionWait =
            lazy {
                val recomposers = ComposeRecomposers(ComposeWindowClassLoader(edtRunner)::find)
                RecompositionWait(recomposers, System::nanoTime, TimeUnit.NANOSECONDS::sleep)
            }
        val focusOwner =
            lazy {
                val targetClicker = TargetClicker(TapPlanner(treeReader.value), clickSender.value)
                FocusOwner(edtRunner, treeReader.value, SettledClick(edtRunner, targetClicker, recompositionWait.value))
            }
        return mapOf(
            COMMAND_DUMP to
                gate.guard(emptyTreeBeforeUiStart) { DumpCommand(edtRunner, treeReader.value) },
            COMMAND_TAP to
                gate.guard(noWindowBeforeUiStart) {
                    TapCommand(edtRunner, TapPlanner(treeReader.value), clickSender.value)
                },
            COMMAND_SCREENSHOT to
                gate.guard(noWindowBeforeUiStart) { ScreenshotCommand(edtRunner, captureSteps(), ScreenCapture()) },
            COMMAND_WAIT to waitCommand(gate, edtRunner, treeReader),
        ) + keyCommandHandlers(gate, focusOwner, lazy { KeySteps(edtRunner, recompositionWait.value) })
    }

    private fun keyCommandHandlers(
        gate: UiStartGate,
        focusOwner: Lazy<FocusOwner>,
        keySteps: Lazy<KeySteps>,
    ): Map<String, CommandHandler> {
        val keySender =
            lazy { KeySender(::dispatchToComponent, selectAllChord(System.getProperty(OS_NAME_PROPERTY).orEmpty())) }
        return mapOf(
            COMMAND_TYPE to
                gate.guard(noWindowBeforeUiStart) { TypeCommand(focusOwner.value, keySteps.value, keySender.value) },
            COMMAND_KEY to
                gate.guard(noWindowBeforeUiStart) { KeyCommand(focusOwner.value, keySteps.value, keySender.value) },
        )
    }

    private fun waitCommand(
        gate: UiStartGate,
        edtRunner: EdtRunner,
        treeReader: Lazy<TreeReader>,
    ): WaitCommand {
        val waitClock = WaitClock(System::nanoTime)
        val checkers =
            gate.guardChecks {
                WaitCheckers(
                    WaitSources(
                        EdtWaitWindowReader(edtRunner, treeReader.value, System::nanoTime),
                        ComposeRecomposers(ComposeWindowClassLoader(edtRunner)::find),
                        waitClock,
                    ),
                )
            }
        return WaitCommand(
            WaitSlots(MAX_CONCURRENT_WAITS),
            WaitLoop(waitClock, TimeUnit.NANOSECONDS::sleep),
            checkers,
        )
    }

    private fun captureSteps(): List<CaptureStep> =
        listOf(
            CaptureStep(CaptureMethod.SKIKO_SNAPSHOT, SkikoSnapshotCapture()),
            CaptureStep(CaptureMethod.PAINT, PaintCapture()),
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
            launchId = config.launchId,
        )
}
