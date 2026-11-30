package dev.cdb.cli.gesture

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
    val pastTense: String,
    val expectedResult: KClass<out CommandResult>,
    val command: (TapTarget, WindowSelector?) -> Command,
    val send: CommandRunner.(String?, Command) -> RunOutcome,
)

internal val TAP_KIND =
    PointerGestureKind(
        "tap",
        TapText.HELP,
        TapText.EXAMPLE,
        "Tapped",
        CommandResult.Tapped::class,
        Command::Tap,
        CommandRunner::run,
    )

internal val DOUBLE_TAP_KIND =
    PointerGestureKind(
        "double-tap",
        GestureText.DOUBLE_TAP_HELP,
        GestureText.DOUBLE_TAP_EXAMPLE,
        "Double-tapped",
        CommandResult.DoubleTapped::class,
        Command::DoubleTap,
        CommandRunner::runIfSupported,
    )

internal val RIGHT_CLICK_KIND =
    PointerGestureKind(
        "right-click",
        GestureText.RIGHT_CLICK_HELP,
        GestureText.RIGHT_CLICK_EXAMPLE,
        "Right-clicked",
        CommandResult.RightClicked::class,
        Command::RightClick,
        CommandRunner::runIfSupported,
    )

internal val HOVER_KIND =
    PointerGestureKind(
        "hover",
        GestureText.HOVER_HELP,
        GestureText.HOVER_EXAMPLE,
        "Hovered over",
        CommandResult.Hovered::class,
        Command::Hover,
        CommandRunner::runIfSupported,
    )
