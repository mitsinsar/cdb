package com.mitsinsar.cdb.cli.mcp

import com.mitsinsar.cdb.cli.CommandRunner
import com.mitsinsar.cdb.cli.attach.AttachTools
import com.mitsinsar.cdb.cli.attach.Attacher
import com.mitsinsar.cdb.cli.devices.DeviceLister
import com.mitsinsar.cdb.cli.devices.ProbeResult
import com.mitsinsar.cdb.cli.kill.AppKiller
import com.mitsinsar.cdb.cli.kill.KillTools
import com.mitsinsar.cdb.cli.launch.LaunchStorage
import com.mitsinsar.cdb.cli.launch.LauncherSetup
import com.mitsinsar.cdb.cli.launch.launcherFor
import com.mitsinsar.cdb.cli.launchrecord.LaunchRecordStore
import com.mitsinsar.cdb.cli.marks.MarkStore
import com.mitsinsar.cdb.cli.selection.DiagnoseNoApp
import com.mitsinsar.cdb.client.discovery.AppDirectory
import com.mitsinsar.cdb.mcp.tools.cdb.AttachRequest
import com.mitsinsar.cdb.mcp.tools.cdb.CdbTools
import com.mitsinsar.cdb.mcp.tools.cdb.CheckTools
import com.mitsinsar.cdb.mcp.tools.cdb.ClipboardTools
import com.mitsinsar.cdb.mcp.tools.cdb.DialogTools
import com.mitsinsar.cdb.mcp.tools.cdb.DumpRequest
import com.mitsinsar.cdb.mcp.tools.cdb.GestureTools
import com.mitsinsar.cdb.mcp.tools.cdb.HookTools
import com.mitsinsar.cdb.mcp.tools.cdb.KeyRequest
import com.mitsinsar.cdb.mcp.tools.cdb.KillRequest
import com.mitsinsar.cdb.mcp.tools.cdb.LaunchRequest
import com.mitsinsar.cdb.mcp.tools.cdb.LifecycleTools
import com.mitsinsar.cdb.mcp.tools.cdb.MenuTools
import com.mitsinsar.cdb.mcp.tools.cdb.RecordTools
import com.mitsinsar.cdb.mcp.tools.cdb.ScreenshotRequest
import com.mitsinsar.cdb.mcp.tools.cdb.TapRequest
import com.mitsinsar.cdb.mcp.tools.cdb.ToolAnswer
import com.mitsinsar.cdb.mcp.tools.cdb.ToolVocabulary
import com.mitsinsar.cdb.mcp.tools.cdb.TypeRequest
import com.mitsinsar.cdb.mcp.tools.cdb.WaitRequest
import com.mitsinsar.cdb.mcp.tools.cdb.WindowTools
import com.mitsinsar.cdb.protocol.discovery.PortFile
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
    val diagnoseNoApp: DiagnoseNoApp,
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
    DialogTools by CliDialogTools(setup.runner, setup.launcher.environment.osName),
    MenuTools by CliMenuTools(setup.runner),
    RecordTools by CliRecordTools(recorder),
    HookTools by CliHookTools(setup.runner) {
    constructor(setup: CliToolsSetup, recorder: McpRecorder) : this(setup, launchStorageOf(setup), recorder)

    private val lister = DeviceLister(setup.directory, setup.probe, setup.diagnoseNoApp)
    private val killer = AppKiller(setup.directory, setup.killTools)
    private val launchCall =
        LaunchCall(launcherFor(setup.launcher) {}::launch, setup.launcher.environment, storage)
    private val attachCall =
        AttachCall(Attacher(setup.directory, setup.attachTools) {}, setup.bundledAgent, setup.directory.home)
    private val waitCall = WaitCall(setup.runner, setup.clock)

    override fun devices(): ToolAnswer = devicesAnswer(lister.list())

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
