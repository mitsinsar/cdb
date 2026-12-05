package com.mitsinsar.cdb.protocol.response

import com.mitsinsar.cdb.protocol.menu.MenuEntry
import com.mitsinsar.cdb.protocol.process.ComposeVersions
import com.mitsinsar.cdb.protocol.process.CpuSample
import com.mitsinsar.cdb.protocol.process.MemoryFacts
import com.mitsinsar.cdb.protocol.process.RuntimeFacts
import com.mitsinsar.cdb.protocol.process.ThreadCounts
import com.mitsinsar.cdb.protocol.process.ThreadSnapshot
import com.mitsinsar.cdb.protocol.request.SLICE_ONE_COMMANDS
import com.mitsinsar.cdb.protocol.tree.UiNode
import com.mitsinsar.cdb.protocol.tree.WindowTree
import com.mitsinsar.cdb.protocol.window.WindowInfo

sealed interface CommandResult {
    data class InfoResult(
        val agentVersion: String,
        val windowCount: Int,
        val commands: List<String> = SLICE_ONE_COMMANDS,
        val isUiStarted: Boolean = true,
        val features: List<String> = emptyList(),
    ) : CommandResult

    data class TreeResult(
        val windows: List<WindowTree>,
        val hasTestTags: Boolean,
        val isComplete: Boolean = true,
    ) : CommandResult

    data class Tapped(
        val node: UiNode?,
        val scrolledSteps: Int = 0,
    ) : CommandResult

    data class Typed(
        val node: UiNode?,
        val characterCount: Int,
        val scrolledSteps: Int = 0,
    ) : CommandResult

    data class Pressed(
        val node: UiNode?,
        val menuItems: List<List<String>> = emptyList(),
        val scrolledSteps: Int = 0,
    ) : CommandResult

    data class DoubleTapped(
        val node: UiNode?,
        val scrolledSteps: Int = 0,
    ) : GestureResult

    data class RightClicked(
        val node: UiNode?,
        val scrolledSteps: Int = 0,
    ) : GestureResult

    data class Hovered(
        val node: UiNode?,
        val scrolledSteps: Int = 0,
    ) : GestureResult

    data class LongPressed(
        val node: UiNode?,
        val scrolledSteps: Int = 0,
    ) : GestureResult

    data class Scrolled(
        val container: UiNode?,
        val steps: Int,
    ) : GestureResult

    data class ScrolledTo(
        val node: UiNode,
        val steps: Int,
    ) : GestureResult

    data class Dragged(
        val from: UiNode?,
        val to: UiNode?,
        val scrolledSteps: Int = 0,
    ) : GestureResult

    data class Matches(
        val nodes: List<UiNode>,
    ) : CommandResult

    data class Asserted(
        val node: UiNode?,
    ) : CommandResult

    data class ClipboardText(
        val text: String?,
    ) : ClipboardResult

    data object ClipboardWritten : ClipboardResult

    data class Pasted(
        val node: UiNode?,
        val characterCount: Int,
        val scrolledSteps: Int = 0,
    ) : ClipboardResult

    data class LogBatch(
        val entries: List<LogEntry>,
        val hasMore: Boolean,
        val captureStartedAt: String,
        val isNewCapture: Boolean,
    ) : HostResult

    data class QuitRequested(
        val closedWindows: Int,
    ) : HostResult

    data class ProcessReport(
        val runtime: RuntimeFacts,
        val memory: MemoryFacts,
        val threads: ThreadCounts,
        val cpu: CpuSample,
        val compose: ComposeVersions,
        val threadDump: List<ThreadSnapshot>? = null,
    ) : HostResult

    data class Waited(
        val outcome: WaitOutcome,
    ) : CommandResult

    data class ScreenshotResult(
        val pngBase64: String,
        val width: Int,
        val height: Int,
        val scale: Double,
        val method: CaptureMethod,
        val tree: WindowTree? = null,
        val isTreeComplete: Boolean = true,
    ) : CommandResult

    data class WindowList(
        val windows: List<WindowInfo>,
    ) : WindowResult

    data class WindowChanged(
        val window: WindowInfo,
    ) : WindowResult

    data class WindowClosed(
        val window: WindowInfo,
        val isClosed: Boolean,
    ) : WindowResult

    data class FileDialogChosen(
        val window: WindowInfo,
        val paths: List<String>,
        val areFilesSet: Boolean,
    ) : WindowResult

    data class FileDialogCancelled(
        val window: WindowInfo,
    ) : WindowResult

    data class WindowRefused(
        val window: WindowInfo,
        val reason: WindowRefusal,
    ) : WindowResult

    data class MenuList(
        val window: WindowInfo,
        val menus: List<MenuEntry>,
    ) : MenuResult

    data class MenuInvoked(
        val window: WindowInfo,
        val path: List<String>,
        val item: MenuEntry,
    ) : MenuResult

    data class States(
        val states: List<AppState>,
        val hasHooks: Boolean,
    ) : HookResult

    data class Routes(
        val routes: List<String>,
        val handlesLinks: Boolean,
        val hasHooks: Boolean,
    ) : HookResult

    data object Opened : HookResult
}

sealed interface HostResult : CommandResult

sealed interface ClipboardResult : HostResult

sealed interface GestureResult : CommandResult

sealed interface WindowResult : CommandResult

sealed interface MenuResult : WindowResult

sealed interface HookResult : CommandResult

enum class WindowRefusal { NOT_A_FRAME, STATE_NOT_SUPPORTED, NOT_FOCUSABLE, FILE_DIALOG, UNKNOWN }

enum class CaptureMethod { SKIKO_SNAPSHOT, PAINT, SCREEN_CAPTURE, UNKNOWN }
