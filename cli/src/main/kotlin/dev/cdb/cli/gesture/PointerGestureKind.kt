package dev.cdb.cli.gesture

import dev.cdb.cli.CommandDraft
import dev.cdb.cli.CommandRunner
import dev.cdb.cli.GestureText
import dev.cdb.cli.RunOutcome
import dev.cdb.cli.TapText
import dev.cdb.protocol.request.Command
import dev.cdb.protocol.request.TapTarget
import dev.cdb.protocol.request.WindowSelector
import dev.cdb.protocol.response.CommandResult
import kotlin.reflect.KClass

internal data class PointerGestureKind(
    val name: String,
    val help: String,
    val example: String,
    val verb: GestureVerb,
    val expectedResult: KClass<out CommandResult>,
    val command: (TapTarget, WindowSelector?) -> Command,
    val send: CommandRunner.(String?, CommandDraft) -> RunOutcome,
)

internal val TAP_KIND =
    PointerGestureKind(
        "tap",
        TapText.HELP,
        TapText.EXAMPLE,
        GestureVerb("Tapped", "Tapped at"),
        CommandResult.Tapped::class,
        Command::Tap,
        CommandRunner::run,
    )

internal val DOUBLE_TAP_KIND =
    PointerGestureKind(
        "double-tap",
        GestureText.DOUBLE_TAP_HELP,
        GestureText.DOUBLE_TAP_EXAMPLE,
        GestureVerb("Double-tapped", "Double-tapped at"),
        CommandResult.DoubleTapped::class,
        Command::DoubleTap,
        CommandRunner::runIfSupported,
    )

internal val RIGHT_CLICK_KIND =
    PointerGestureKind(
        "right-click",
        GestureText.RIGHT_CLICK_HELP,
        GestureText.RIGHT_CLICK_EXAMPLE,
        GestureVerb("Right-clicked", "Right-clicked at"),
        CommandResult.RightClicked::class,
        Command::RightClick,
        CommandRunner::runIfSupported,
    )

internal val HOVER_KIND =
    PointerGestureKind(
        "hover",
        GestureText.HOVER_HELP,
        GestureText.HOVER_EXAMPLE,
        GestureVerb("Hovered over", "Hovered over"),
        CommandResult.Hovered::class,
        Command::Hover,
        CommandRunner::runIfSupported,
    )
