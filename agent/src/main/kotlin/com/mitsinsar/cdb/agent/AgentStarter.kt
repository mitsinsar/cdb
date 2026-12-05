package com.mitsinsar.cdb.agent

import com.mitsinsar.cdb.agent.check.AssertCommand
import com.mitsinsar.cdb.agent.check.FindCommand
import com.mitsinsar.cdb.agent.clipboard.PasteKeys
import com.mitsinsar.cdb.agent.clipboard.clipboardCommandHandlers
import com.mitsinsar.cdb.agent.dialog.dialogCommandHandlers
import com.mitsinsar.cdb.agent.discovery.PortFileWriter
import com.mitsinsar.cdb.agent.edt.EDT_TIMEOUT_MS
import com.mitsinsar.cdb.agent.edt.EdtRunner
import com.mitsinsar.cdb.agent.hooks.hookCommandHandlers
import com.mitsinsar.cdb.agent.info.InfoAnnouncement
import com.mitsinsar.cdb.agent.info.InfoCommand
import com.mitsinsar.cdb.agent.input.EdtTargetPointer
import com.mitsinsar.cdb.agent.input.FocusOwner
import com.mitsinsar.cdb.agent.input.KeyCommand
import com.mitsinsar.cdb.agent.input.KeyInput
import com.mitsinsar.cdb.agent.input.KeySender
import com.mitsinsar.cdb.agent.input.KeySteps
import com.mitsinsar.cdb.agent.input.PointerEvents
import com.mitsinsar.cdb.agent.input.PointerPlanner
import com.mitsinsar.cdb.agent.input.PointingRetries
import com.mitsinsar.cdb.agent.input.SettledClick
import com.mitsinsar.cdb.agent.input.TapCommand
import com.mitsinsar.cdb.agent.input.TargetPointer
import com.mitsinsar.cdb.agent.input.TargetWait
import com.mitsinsar.cdb.agent.input.TypeCommand
import com.mitsinsar.cdb.agent.input.dispatchToComponent
import com.mitsinsar.cdb.agent.input.osName
import com.mitsinsar.cdb.agent.input.pasteChord
import com.mitsinsar.cdb.agent.input.selectAllChord
import com.mitsinsar.cdb.agent.menu.hasScreenMenuBar
import com.mitsinsar.cdb.agent.menu.menuCommandHandlers
import com.mitsinsar.cdb.agent.menu.menuShortcutRouter
import com.mitsinsar.cdb.agent.screenshot.CaptureStep
import com.mitsinsar.cdb.agent.screenshot.PaintCapture
import com.mitsinsar.cdb.agent.screenshot.ScreenCapture
import com.mitsinsar.cdb.agent.screenshot.ScreenshotCommand
import com.mitsinsar.cdb.agent.screenshot.SkikoSnapshotCapture
import com.mitsinsar.cdb.agent.screenshot.TreeCapture
import com.mitsinsar.cdb.agent.server.AgentServer
import com.mitsinsar.cdb.agent.server.CommandHandler
import com.mitsinsar.cdb.agent.server.ConnectionHandler
import com.mitsinsar.cdb.agent.server.RequestDispatcher
import com.mitsinsar.cdb.agent.server.TokenGenerator
import com.mitsinsar.cdb.agent.startup.AwtEventQueueThreadCheck
import com.mitsinsar.cdb.agent.startup.UiStartGate
import com.mitsinsar.cdb.agent.startup.emptyTreeBeforeUiStart
import com.mitsinsar.cdb.agent.startup.infoBeforeUiStart
import com.mitsinsar.cdb.agent.startup.noWindowBeforeUiStart
import com.mitsinsar.cdb.agent.tree.AccessibilityTreeReader
import com.mitsinsar.cdb.agent.tree.ComposeSemanticsReader
import com.mitsinsar.cdb.agent.tree.DumpCommand
import com.mitsinsar.cdb.agent.tree.EdtTreeReader
import com.mitsinsar.cdb.agent.tree.FocusAnnouncementRetry
import com.mitsinsar.cdb.agent.tree.TreeReader
import com.mitsinsar.cdb.agent.tree.findShowingWindow
import com.mitsinsar.cdb.agent.wait.EdtWaitWindowReader
import com.mitsinsar.cdb.agent.wait.MAX_CONCURRENT_WAITS
import com.mitsinsar.cdb.agent.wait.RecomposerState
import com.mitsinsar.cdb.agent.wait.WaitCheckers
import com.mitsinsar.cdb.agent.wait.WaitClock
import com.mitsinsar.cdb.agent.wait.WaitCommand
import com.mitsinsar.cdb.agent.wait.WaitLoop
import com.mitsinsar.cdb.agent.wait.WaitSlots
import com.mitsinsar.cdb.agent.wait.WaitSources
import com.mitsinsar.cdb.agent.wait.WaitWindowReader
import com.mitsinsar.cdb.agent.window.windowCommandHandlers
import com.mitsinsar.cdb.protocol.ProtocolVersion
import com.mitsinsar.cdb.protocol.discovery.PortFile
import com.mitsinsar.cdb.protocol.request.COMMAND_ASSERT
import com.mitsinsar.cdb.protocol.request.COMMAND_DUMP
import com.mitsinsar.cdb.protocol.request.COMMAND_FIND
import com.mitsinsar.cdb.protocol.request.COMMAND_INFO
import com.mitsinsar.cdb.protocol.request.COMMAND_KEY
import com.mitsinsar.cdb.protocol.request.COMMAND_SCREENSHOT
import com.mitsinsar.cdb.protocol.request.COMMAND_TAP
import com.mitsinsar.cdb.protocol.request.COMMAND_TYPE
import com.mitsinsar.cdb.protocol.request.COMMAND_WAIT
import com.mitsinsar.cdb.protocol.response.CaptureMethod
import java.awt.Toolkit
import java.lang.instrument.Instrumentation
import java.time.Instant
import java.util.concurrent.TimeUnit

private const val ALREADY_RUNNING_LINE = "cdb: agent already running in this process; not starting another."

internal object AgentStarter {
    private val startClaim = StartClaim()

    fun start(
        readConfig: () -> AgentConfig,
        instrumentation: Instrumentation,
    ) {
        if (!startClaim.claim()) {
            System.err.println(ALREADY_RUNNING_LINE)
            return
        }
        runCatching { serve(readConfig(), instrumentation) }
            .onFailure { error ->
                startClaim.release()
                System.err.println("cdb: agent not started: $error")
            }
    }

    private fun serve(
        config: AgentConfig,
        instrumentation: Instrumentation,
    ) {
        val token = TokenGenerator.generate()
        val dispatcher = RequestDispatcher(token, commandHandlers(config, instrumentation))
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

    private fun commandHandlers(
        config: AgentConfig,
        instrumentation: Instrumentation,
    ): Map<String, CommandHandler> {
        val gate = UiStartGate(AwtEventQueueThreadCheck)
        val edtRunner = EdtRunner(EDT_TIMEOUT_MS, System::nanoTime)
        val recomposition = RecompositionSources(edtRunner)
        val windowSetup = lazy { windowCommandSetup(edtRunner, recomposition, instrumentation) }
        val shortcutRouter = lazy { menuShortcutRouter(windowSetup.value) }
        val contentHandlers = contentCommandHandlers(gate, ContentSources(edtRunner, recomposition, shortcutRouter))
        val windowHandlers =
            windowCommandHandlers(gate, windowSetup) + dialogCommandHandlers(gate, windowSetup) +
                menuCommandHandlers(gate, windowSetup)
        val appHandlers = appCommandHandlers(gate, edtRunner)
        val hookHandlers = hookCommandHandlers(gate, edtRunner, recomposition.recompositionWait)
        val commands =
            listOf(COMMAND_INFO) + contentHandlers.keys + windowHandlers.keys + appHandlers.keys + hookHandlers.keys
        val announcement = InfoAnnouncement(config.agentVersion, commands)
        val infoHandler =
            gate.guard(infoBeforeUiStart(announcement)) {
                InfoCommand(announcement, edtRunner)
            }
        return mapOf(COMMAND_INFO to infoHandler) + contentHandlers + windowHandlers + appHandlers + hookHandlers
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
        sources: ContentSources,
    ): Map<String, CommandHandler> {
        val (edtRunner, recomposition) = sources
        val treeReader = lazy { AccessibilityTreeReader(ComposeSemanticsReader(), System::nanoTime) }
        val pointerEvents = lazy(::systemQueuePointerEvents)
        val recompositionWait = recomposition.recompositionWait
        val announcementRetry = FocusAnnouncementRetry(System::nanoTime, TimeUnit.NANOSECONDS::sleep)
        val targetWait = TargetWait(System::nanoTime, TimeUnit.NANOSECONDS::sleep)
        val edtTargetPointer =
            lazy {
                val targetPointer = targetPointerOf(treeReader.value, pointerEvents.value)
                EdtTargetPointer(edtRunner, targetPointer, PointingRetries(announcementRetry, targetWait))
            }
        val edtTreeReader = lazy { EdtTreeReader(edtRunner, treeReader.value, announcementRetry) }
        val treeCapture = lazy { TreeCapture(edtRunner, treeReader.value, announcementRetry) }
        val scrollIntoView = lazy { scrollIntoViewOf(sources, edtTreeReader.value, pointerEvents.value) }
        val focusOwner =
            lazy {
                val settledClick = SettledClick(edtTargetPointer.value, recompositionWait.value, targetWait)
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
                        recomposition.recomposers,
                    ),
            ) +
            textInputCommandHandlers(gate, focusOwner, sources) +
            gestureCommandHandlers(
                gate,
                GestureInput(edtTargetPointer, pointerEvents, recompositionWait, edtTreeReader, scrollIntoView),
            )
    }

    private fun targetPointerOf(
        treeReader: TreeReader,
        pointerEvents: PointerEvents,
    ): TargetPointer = TargetPointer(PointerPlanner(treeReader, ::hasScreenMenuBar, ::findShowingWindow), pointerEvents)

    private fun textInputCommandHandlers(
        gate: UiStartGate,
        focusOwner: Lazy<FocusOwner>,
        sources: ContentSources,
    ): Map<String, CommandHandler> {
        val keySteps = lazy { KeySteps(sources.edtRunner, sources.recomposition.recompositionWait.value) }
        val keySender = lazy { KeySender(::dispatchToComponent, selectAllChord(osName())) }
        val pasteKeys = lazy { PasteKeys(keySteps.value, keySender.value, pasteChord(osName())) }
        return mapOf(
            COMMAND_TYPE to
                gate.guard(noWindowBeforeUiStart) { TypeCommand(focusOwner.value, keySteps.value, keySender.value) },
            COMMAND_KEY to
                gate.guard(noWindowBeforeUiStart) {
                    KeyCommand(
                        focusOwner.value,
                        keySteps.value,
                        KeyInput(keySender.value, sources.shortcutRouter.value),
                    )
                },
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

private fun systemQueuePointerEvents(): PointerEvents =
    PointerEvents({ Toolkit.getDefaultToolkit().systemEventQueue }, System::currentTimeMillis)

private fun screenshotCommand(treeCapture: TreeCapture): ScreenshotCommand =
    ScreenshotCommand(treeCapture, captureSteps(), ScreenCapture())

private fun captureSteps(): List<CaptureStep> =
    listOf(
        CaptureStep(CaptureMethod.SKIKO_SNAPSHOT, SkikoSnapshotCapture()),
        CaptureStep(CaptureMethod.PAINT, PaintCapture()),
    )
