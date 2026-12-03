package dev.cdb.cli.mcp

import dev.cdb.cli.CommandRunner
import dev.cdb.cli.attach.AttachTools
import dev.cdb.cli.attach.Attacher
import dev.cdb.cli.devices.DeviceLister
import dev.cdb.cli.devices.ProbeResult
import dev.cdb.cli.kill.AppKiller
import dev.cdb.cli.kill.KillTools
import dev.cdb.cli.launch.LaunchStorage
import dev.cdb.cli.launch.LauncherSetup
import dev.cdb.cli.launch.launcherFor
import dev.cdb.cli.launchrecord.LaunchRecordStore
import dev.cdb.cli.marks.MarkStore
import dev.cdb.client.discovery.AppDirectory
import dev.cdb.mcp.tools.cdb.AttachRequest
import dev.cdb.mcp.tools.cdb.CdbTools
import dev.cdb.mcp.tools.cdb.CheckTools
import dev.cdb.mcp.tools.cdb.ClipboardTools
import dev.cdb.mcp.tools.cdb.DumpRequest
import dev.cdb.mcp.tools.cdb.GestureTools
import dev.cdb.mcp.tools.cdb.HookTools
import dev.cdb.mcp.tools.cdb.KeyRequest
import dev.cdb.mcp.tools.cdb.KillRequest
import dev.cdb.mcp.tools.cdb.LaunchRequest
import dev.cdb.mcp.tools.cdb.LifecycleTools
import dev.cdb.mcp.tools.cdb.RecordTools
import dev.cdb.mcp.tools.cdb.ScreenshotRequest
import dev.cdb.mcp.tools.cdb.TapRequest
import dev.cdb.mcp.tools.cdb.ToolAnswer
import dev.cdb.mcp.tools.cdb.ToolVocabulary
import dev.cdb.mcp.tools.cdb.TypeRequest
import dev.cdb.mcp.tools.cdb.WaitRequest
import dev.cdb.mcp.tools.cdb.WindowTools
import dev.cdb.protocol.discovery.PortFile
import java.nio.file.Path

internal data class CliToolsSetup(
    val directory: AppDirectory,
    val runner: CommandRunner,
    val probe: (PortFile) -> ProbeResult,
    val killTools: KillTools,
    val launcher: LauncherSetup,
    val attachTools: AttachTools,
    val bundledAgent: Path?,
    val clock: () -> Long,
    val lifecycle: LifecycleSetup,
    val marks: MarkStore,
)

internal class CliCdbTools private constructor(
    private val setup: CliToolsSetup,
    storage: LaunchStorage,
    recorder: McpRecorder,
) : CdbTools,
    ToolVocabulary by CliToolVocabulary,
    GestureTools by CliGestureTools(setup.runner),
    CheckTools by CliCheckTools(setup.runner),
    ClipboardTools by CliClipboardTools(setup.runner),
    LifecycleTools by cliLifecycleToolsOf(setup, storage),
    WindowTools by cliWindowToolsOf(setup),
    RecordTools by CliRecordTools(recorder),
    HookTools by CliHookTools(setup.runner) {
    constructor(setup: CliToolsSetup, recorder: McpRecorder) : this(setup, launchStorageOf(setup), recorder)

    private val lister = DeviceLister(setup.directory, setup.probe)
    private val killer = AppKiller(setup.directory, setup.killTools)
    private val launchCall =
        LaunchCall(launcherFor(setup.launcher) {}, setup.launcher.environment, storage)
    private val attachCall =
        AttachCall(Attacher(setup.directory, setup.attachTools) {}, setup.bundledAgent, setup.directory.home)
    private val waitCall = WaitCall(setup.runner, setup.clock)

    override fun devices(): ToolAnswer = devicesAnswer(lister.list(), setup.directory.home)

    override fun launch(request: LaunchRequest): ToolAnswer = launchCall.launch(request)

    override fun attach(request: AttachRequest): ToolAnswer = attachCall.attach(request)

    override fun kill(request: KillRequest): ToolAnswer = killApps(request, killer)

    override fun dump(request: DumpRequest): ToolAnswer = dumpTree(request, setup.runner)

    override fun tap(request: TapRequest): ToolAnswer = tapElement(request, setup.runner)

    override fun type(request: TypeRequest): ToolAnswer = typeText(request, setup.runner)

    override fun key(request: KeyRequest): ToolAnswer = pressKeys(request, setup.runner)

    override fun wait(request: WaitRequest): ToolAnswer = waitCall.waitFor(request)

    override fun screenshot(request: ScreenshotRequest): ToolAnswer = takeScreenshot(request, setup.runner, setup.marks)
}

private fun launchStorageOf(setup: CliToolsSetup): LaunchStorage {
    val home = setup.directory.home
    return LaunchStorage(home, LaunchRecordStore(home, setup.launcher.warn))
}
