package com.mitsinsar.cdb.cli.gesture

import com.mitsinsar.cdb.cli.CommandDraft
import com.mitsinsar.cdb.cli.CommandRunner
import com.mitsinsar.cdb.cli.GestureText
import com.mitsinsar.cdb.cli.RunOutcome
import com.mitsinsar.cdb.cli.TapText
import com.mitsinsar.cdb.protocol.request.Command
import com.mitsinsar.cdb.protocol.request.TapTarget
import com.mitsinsar.cdb.protocol.request.WindowSelector
import com.mitsinsar.cdb.protocol.response.CommandResult
import kotlin.reflect.KClass

internal data class PointerGestureAim(
    val target: TapTarget,
    val window: WindowSelector?,
    val waitMs: Long,
    val scrollIntoView: Boolean = true,
)

internal data class PointerGestureKind(
    val name: String,
    val help: String,
    val example: String,
    val verb: GestureVerb,
    val expectedResult: KClass<out CommandResult>,
    val command: (PointerGestureAim) -> Command,
    val send: CommandRunner.(String?, CommandDraft) -> RunOutcome,
)

internal val TAP_KIND =
    PointerGestureKind(
        "tap",
        TapText.HELP,
        TapText.EXAMPLE,
        GestureVerb("Tapped", "Tapped at"),
        CommandResult.Tapped::class,
        { request -> Command.Tap(request.target, request.window, request.waitMs, request.scrollIntoView) },
        CommandRunner::run,
    )

internal val DOUBLE_TAP_KIND =
    PointerGestureKind(
        "double-tap",
        GestureText.DOUBLE_TAP_HELP,
        GestureText.DOUBLE_TAP_EXAMPLE,
        GestureVerb("Double-tapped", "Double-tapped at"),
        CommandResult.DoubleTapped::class,
        { request -> Command.DoubleTap(request.target, request.window, request.waitMs, request.scrollIntoView) },
        CommandRunner::runIfSupported,
    )

internal val RIGHT_CLICK_KIND =
    PointerGestureKind(
        "right-click",
        GestureText.RIGHT_CLICK_HELP,
        GestureText.RIGHT_CLICK_EXAMPLE,
        GestureVerb("Right-clicked", "Right-clicked at"),
        CommandResult.RightClicked::class,
        { request -> Command.RightClick(request.target, request.window, request.waitMs, request.scrollIntoView) },
        CommandRunner::runIfSupported,
    )

internal val HOVER_KIND =
    PointerGestureKind(
        "hover",
        GestureText.HOVER_HELP,
        GestureText.HOVER_EXAMPLE,
        GestureVerb("Hovered over", "Hovered over"),
        CommandResult.Hovered::class,
        { request -> Command.Hover(request.target, request.window, request.waitMs, request.scrollIntoView) },
        CommandRunner::runIfSupported,
    )
