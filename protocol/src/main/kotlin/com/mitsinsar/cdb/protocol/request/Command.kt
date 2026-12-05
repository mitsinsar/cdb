package com.mitsinsar.cdb.protocol.request

import com.mitsinsar.cdb.protocol.tree.Point

const val SHORTEST_WAIT_POLL_MS = 1L

sealed interface Command {
    data object Info : Command

    data class Dump(
        val window: WindowSelector?,
    ) : Command

    data class Tap(
        val target: TapTarget,
        val window: WindowSelector?,
        override val targetWaitMs: Long = NO_TARGET_WAIT_MS,
        override val scrollIntoView: Boolean = true,
    ) : ScrollsIntoView

    data class Screenshot(
        val window: WindowSelector?,
        val withTree: Boolean = false,
    ) : Command

    data class Wait(
        val condition: WaitCondition,
        val window: WindowSelector?,
        val timeoutMs: Long,
        val pollMs: Long,
        val quietForMs: Long,
    ) : Command

    data class Type(
        val text: String,
        val target: TapTarget?,
        val window: WindowSelector?,
        val clear: Boolean = false,
        override val targetWaitMs: Long = NO_TARGET_WAIT_MS,
        override val scrollIntoView: Boolean = true,
    ) : ScrollsIntoView

    data class Key(
        val keys: List<KeyPress>,
        val target: TapTarget?,
        val window: WindowSelector?,
        override val targetWaitMs: Long = NO_TARGET_WAIT_MS,
        override val scrollIntoView: Boolean = true,
    ) : ScrollsIntoView

    data class Find(
        val target: TapTarget,
        val window: WindowSelector?,
    ) : Command

    data class Assert(
        val target: TapTarget,
        val check: ElementCheck,
        val window: WindowSelector?,
    ) : Command

    data class Logs(
        val after: Long,
        val limit: Int,
    ) : HostCommand

    data object Quit : HostCommand

    data class ProcessInfo(
        val withThreads: Boolean = false,
    ) : HostCommand

    data object ClipboardGet : ClipboardCommand

    data class ClipboardSet(
        val text: String,
    ) : ClipboardCommand

    data class Paste(
        val text: String,
        val target: TapTarget?,
        val window: WindowSelector?,
        val restore: Boolean,
        override val targetWaitMs: Long = NO_TARGET_WAIT_MS,
        override val scrollIntoView: Boolean = true,
    ) : ClipboardCommand,
        ScrollsIntoView

    data class DoubleTap(
        val target: TapTarget,
        override val window: WindowSelector?,
        override val targetWaitMs: Long = NO_TARGET_WAIT_MS,
        override val scrollIntoView: Boolean = true,
    ) : GestureCommand,
        ScrollsIntoView

    data class RightClick(
        val target: TapTarget,
        override val window: WindowSelector?,
        override val targetWaitMs: Long = NO_TARGET_WAIT_MS,
        override val scrollIntoView: Boolean = true,
    ) : GestureCommand,
        ScrollsIntoView

    data class Hover(
        val target: TapTarget,
        override val window: WindowSelector?,
        override val targetWaitMs: Long = NO_TARGET_WAIT_MS,
        override val scrollIntoView: Boolean = true,
    ) : GestureCommand,
        ScrollsIntoView

    data class LongPress(
        val target: TapTarget,
        override val window: WindowSelector?,
        val holdMs: Long,
        override val targetWaitMs: Long = NO_TARGET_WAIT_MS,
        override val scrollIntoView: Boolean = true,
    ) : GestureCommand,
        ScrollsIntoView

    data class Scroll(
        val container: TapTarget?,
        override val window: WindowSelector?,
        val direction: ScrollDirection,
        val steps: Int,
        override val targetWaitMs: Long = NO_TARGET_WAIT_MS,
    ) : GestureCommand,
        TargetWaiting

    data class ScrollTo(
        val target: TapTarget,
        override val window: WindowSelector?,
        val maxSteps: Int = SCROLL_TO_DEFAULT_MAX_STEPS,
        override val targetWaitMs: Long = DEFAULT_TARGET_WAIT_MS,
    ) : GestureCommand,
        TargetWaiting

    data class ScrollUntil(
        val target: TapTarget,
        val container: TapTarget?,
        override val window: WindowSelector?,
        val direction: ScrollDirection,
        val maxSteps: Int,
        val timeoutMs: Long,
    ) : GestureCommand

    data class Drag(
        val from: TapTarget,
        val to: TapTarget,
        override val window: WindowSelector?,
        val steps: Int,
        val durationMs: Long,
        val via: List<Point> = emptyList(),
        override val targetWaitMs: Long = NO_TARGET_WAIT_MS,
        override val scrollIntoView: Boolean = true,
    ) : GestureCommand,
        ScrollsIntoView

    data object ListWindows : WindowCommand

    data class ChangeWindow(
        val window: WindowSelector?,
        val change: WindowChange,
    ) : WindowCommand

    data class DialogChoose(
        val window: WindowSelector?,
        val paths: List<String>,
    ) : WindowCommand

    data class DialogCancel(
        val window: WindowSelector?,
    ) : WindowCommand

    data class ListMenu(
        val window: WindowSelector?,
    ) : MenuCommand

    data class InvokeMenu(
        val window: WindowSelector?,
        val path: List<String>,
    ) : MenuCommand

    data class ReadState(
        val selection: StateSelection,
    ) : HookCommand

    data object ListRoutes : HookCommand

    data class Open(
        val target: OpenTarget,
    ) : HookCommand
}

sealed interface HostCommand : Command

sealed interface ClipboardCommand : HostCommand

sealed interface WindowCommand : Command

sealed interface MenuCommand : WindowCommand

sealed interface HookCommand : Command

sealed interface TargetWaiting : Command {
    val targetWaitMs: Long
}

sealed interface ScrollsIntoView : TargetWaiting {
    val scrollIntoView: Boolean
}

sealed interface GestureCommand : Command {
    val window: WindowSelector?
}

sealed interface WindowSelector {
    data class ByTitle(
        val title: String,
    ) : WindowSelector

    data class ByIndex(
        val index: Int,
    ) : WindowSelector
}

sealed interface TapTarget {
    data class ByText(
        val text: String,
        val match: TextMatch,
        val index: Int?,
        val role: String? = null,
    ) : TapTarget

    data class ByTag(
        val tag: String,
        val index: Int?,
        val role: String? = null,
    ) : TapTarget

    data class ByRole(
        val role: String,
        val index: Int?,
    ) : TapTarget

    data class At(
        val x: Double,
        val y: Double,
    ) : TapTarget

    data class ByMark(
        val number: Int,
        val element: MarkedElement,
    ) : TapTarget
}

enum class TextMatch { EXACT, CONTAINS, REGEX }
