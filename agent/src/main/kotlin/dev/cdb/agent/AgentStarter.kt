package dev.cdb.agent

import dev.cdb.agent.check.AssertCommand
import dev.cdb.agent.check.FindCommand
import dev.cdb.agent.clipboard.PasteKeys
import dev.cdb.agent.clipboard.clipboardCommandHandlers
import dev.cdb.agent.discovery.PortFileWriter
import dev.cdb.agent.edt.EDT_TIMEOUT_MS
import dev.cdb.agent.edt.EdtRunner
import dev.cdb.agent.info.InfoAnnouncement
import dev.cdb.agent.info.InfoCommand
import dev.cdb.agent.input.EdtTargetPointer
import dev.cdb.agent.input.FocusOwner
import dev.cdb.agent.input.KeyCommand
import dev.cdb.agent.input.KeySender
import dev.cdb.agent.input.KeySteps
import dev.cdb.agent.input.PointerEvents
import dev.cdb.agent.input.PointerPlanner
import dev.cdb.agent.input.RecompositionWait
import dev.cdb.agent.input.SettledClick
import dev.cdb.agent.input.TapCommand
import dev.cdb.agent.input.TargetPointer
import dev.cdb.agent.input.TypeCommand
import dev.cdb.agent.input.dispatchToComponent
import dev.cdb.agent.input.osName
import dev.cdb.agent.input.pasteChord
import dev.cdb.agent.input.selectAllChord
import dev.cdb.agent.screenshot.CaptureStep
import dev.cdb.agent.screenshot.PaintCapture
import dev.cdb.agent.screenshot.ScreenCapture
import dev.cdb.agent.screenshot.ScreenshotCommand
import dev.cdb.agent.screenshot.SkikoSnapshotCapture
import dev.cdb.agent.screenshot.TreeCapture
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
import dev.cdb.agent.tree.EdtTreeReader
import dev.cdb.agent.tree.FocusAnnouncementRetry
import dev.cdb.agent.wait.ComposeRecomposers
import dev.cdb.agent.wait.ComposeWindowClassLoader
import dev.cdb.agent.wait.EdtWaitWindowReader
import dev.cdb.agent.wait.MAX_CONCURRENT_WAITS
import dev.cdb.agent.wait.RecomposerState
import dev.cdb.agent.wait.WaitCheckers
import dev.cdb.agent.wait.WaitClock
import dev.cdb.agent.wait.WaitCommand
import dev.cdb.agent.wait.WaitLoop
import dev.cdb.agent.wait.WaitSlots
import dev.cdb.agent.wait.WaitSources
import dev.cdb.agent.wait.WaitWindowReader
import dev.cdb.agent.window.WindowCommandSetup
import dev.cdb.agent.window.windowCommandHandlers
import dev.cdb.protocol.ProtocolVersion
import dev.cdb.protocol.discovery.PortFile
import dev.cdb.protocol.request.COMMAND_ASSERT
import dev.cdb.protocol.request.COMMAND_DUMP
import dev.cdb.protocol.request.COMMAND_FIND
import dev.cdb.protocol.request.COMMAND_INFO
import dev.cdb.protocol.request.COMMAND_KEY
import dev.cdb.protocol.request.COMMAND_SCREENSHOT
import dev.cdb.protocol.request.COMMAND_TAP
import dev.cdb.protocol.request.COMMAND_TYPE
import dev.cdb.protocol.request.COMMAND_WAIT
import dev.cdb.protocol.response.CaptureMethod
import java.awt.AWTEvent
import java.awt.Toolkit
import java.time.Instant
import java.util.concurrent.TimeUnit

private const val ALREADY_RUNNING_LINE = "cdb: agent already running in this process; not starting another."

internal object AgentStarter {
    private val startClaim = StartClaim()

    fun start(readConfig: () -> AgentConfig) {
        if (!startClaim.claim()) {
            System.err.println(ALREADY_RUNNING_LINE)
            return
        }
        runCatching { serve(readConfig()) }
            .onFailure { error ->
                startClaim.release()
                System.err.println("cdb: agent not started: $error")
            }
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
        val contentHandlers = contentCommandHandlers(gate, edtRunner)
        val windowHandlers = windowCommandHandlers(gate, WindowCommandSetup(edtRunner, ::postToEventQueue))
        val appHandlers = appCommandHandlers(gate, edtRunner)
        val commands = listOf(COMMAND_INFO) + contentHandlers.keys + windowHandlers.keys + appHandlers.keys
        val announcement = InfoAnnouncement(config.agentVersion, commands)
        val infoHandler =
            gate.guard(infoBeforeUiStart(announcement)) {
                InfoCommand(announcement, edtRunner)
            }
        return mapOf(COMMAND_INFO to infoHandler) + contentHandlers + windowHandlers + appHandlers
    }

    private fun treeCommandHandlers(
        gate: UiStartGate,
        edtTreeReader: Lazy<EdtTreeReader>,
    ): Map<String, CommandHandler> =
        mapOf(
            COMMAND_DUMP to
                gate.guard(emptyTreeBeforeUiStart) { DumpCommand(edtTreeReader.value) },
            COMMAND_FIND to
                gate.guard(noWindowBeforeUiStart) { FindCommand(edtTreeReader.value) },
            COMMAND_ASSERT to
                gate.guard(noWindowBeforeUiStart) { AssertCommand(edtTreeReader.value) },
        )

    private fun contentCommandHandlers(
        gate: UiStartGate,
        edtRunner: EdtRunner,
    ): Map<String, CommandHandler> {
        val treeReader = lazy { AccessibilityTreeReader(ComposeSemanticsReader(), System::nanoTime) }
        val pointerEvents =
            lazy { PointerEvents({ Toolkit.getDefaultToolkit().systemEventQueue }, System::currentTimeMillis) }
        val recomposers = lazy { ComposeRecomposers(ComposeWindowClassLoader(edtRunner)::find) }
        val recompositionWait =
            lazy { RecompositionWait(recomposers.value, System::nanoTime, TimeUnit.NANOSECONDS::sleep) }
        val announcementRetry = FocusAnnouncementRetry(System::nanoTime, TimeUnit.NANOSECONDS::sleep)
        val edtTargetPointer =
            lazy {
                val targetPointer = TargetPointer(PointerPlanner(treeReader.value), pointerEvents.value)
                EdtTargetPointer(edtRunner, targetPointer, announcementRetry)
            }
        val edtTreeReader = lazy { EdtTreeReader(edtRunner, treeReader.value, announcementRetry) }
        val treeCapture = lazy { TreeCapture(edtRunner, treeReader.value, announcementRetry) }
        val focusOwner =
            lazy {
                val settledClick = SettledClick(edtTargetPointer.value, recompositionWait.value)
                FocusOwner(edtRunner, treeReader.value, settledClick)
            }
        return treeCommandHandlers(gate, edtTreeReader) +
            mapOf(
                COMMAND_TAP to
                    gate.guard(noWindowBeforeUiStart) { TapCommand(edtTargetPointer.value) },
                COMMAND_SCREENSHOT to
                    gate.guard(noWindowBeforeUiStart) { screenshotCommand(treeCapture.value) },
                COMMAND_WAIT to
                    waitCommand(
                        gate,
                        lazy { EdtWaitWindowReader(edtRunner, treeReader.value, System::nanoTime) },
                        recomposers,
                    ),
            ) +
            textInputCommandHandlers(gate, focusOwner, lazy { KeySteps(edtRunner, recompositionWait.value) }) +
            gestureCommandHandlers(
                gate,
                GestureInput(edtTargetPointer, pointerEvents, recompositionWait, edtTreeReader),
            )
    }

    private fun textInputCommandHandlers(
        gate: UiStartGate,
        focusOwner: Lazy<FocusOwner>,
        keySteps: Lazy<KeySteps>,
    ): Map<String, CommandHandler> {
        val keySender = lazy { KeySender(::dispatchToComponent, selectAllChord(osName())) }
        val pasteKeys = lazy { PasteKeys(keySteps.value, keySender.value, pasteChord(osName())) }
        return mapOf(
            COMMAND_TYPE to
                gate.guard(noWindowBeforeUiStart) { TypeCommand(focusOwner.value, keySteps.value, keySender.value) },
            COMMAND_KEY to
                gate.guard(noWindowBeforeUiStart) { KeyCommand(focusOwner.value, keySteps.value, keySender.value) },
        ) + clipboardCommandHandlers(gate, focusOwner, pasteKeys)
    }

    private fun waitCommand(
        gate: UiStartGate,
        windowReader: Lazy<WaitWindowReader>,
        recomposers: Lazy<RecomposerState>,
    ): WaitCommand {
        val waitClock = WaitClock(System::nanoTime)
        val checkers = gate.guardChecks { WaitCheckers(WaitSources(windowReader.value, recomposers.value, waitClock)) }
        return WaitCommand(
            WaitSlots(MAX_CONCURRENT_WAITS),
            WaitLoop(waitClock, TimeUnit.NANOSECONDS::sleep),
            checkers,
        )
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
            launchId = config.launchId,
            isAttached = config.isAttached,
        )
}

private fun postToEventQueue(event: AWTEvent) = Toolkit.getDefaultToolkit().systemEventQueue.postEvent(event)

private fun screenshotCommand(treeCapture: TreeCapture): ScreenshotCommand =
    ScreenshotCommand(treeCapture, captureSteps(), ScreenCapture())

private fun captureSteps(): List<CaptureStep> =
    listOf(
        CaptureStep(CaptureMethod.SKIKO_SNAPSHOT, SkikoSnapshotCapture()),
        CaptureStep(CaptureMethod.PAINT, PaintCapture()),
    )
