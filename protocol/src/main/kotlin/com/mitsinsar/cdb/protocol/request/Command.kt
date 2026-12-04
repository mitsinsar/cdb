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
        val targetWaitMs: Long = NO_TARGET_WAIT_MS,
    ) : Command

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
        val targetWaitMs: Long = NO_TARGET_WAIT_MS,
    ) : Command

    data class Key(
        val keys: List<KeyPress>,
        val target: TapTarget?,
        val window: WindowSelector?,
        val targetWaitMs: Long = NO_TARGET_WAIT_MS,
    ) : Command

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
        val targetWaitMs: Long = NO_TARGET_WAIT_MS,
    ) : ClipboardCommand

    data class DoubleTap(
        val target: TapTarget,
        override val window: WindowSelector?,
        val targetWaitMs: Long = NO_TARGET_WAIT_MS,
    ) : GestureCommand

    data class RightClick(
        val target: TapTarget,
        override val window: WindowSelector?,
        val targetWaitMs: Long = NO_TARGET_WAIT_MS,
    ) : GestureCommand

    data class Hover(
        val target: TapTarget,
        override val window: WindowSelector?,
        val targetWaitMs: Long = NO_TARGET_WAIT_MS,
    ) : GestureCommand

    data class LongPress(
        val target: TapTarget,
        override val window: WindowSelector?,
        val holdMs: Long,
        val targetWaitMs: Long = NO_TARGET_WAIT_MS,
    ) : GestureCommand

    data class Scroll(
        val container: TapTarget?,
        override val window: WindowSelector?,
        val direction: ScrollDirection,
        val steps: Int,
        val targetWaitMs: Long = NO_TARGET_WAIT_MS,
    ) : GestureCommand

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
        val targetWaitMs: Long = NO_TARGET_WAIT_MS,
    ) : GestureCommand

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

sealed interface HookCommand : Command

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
