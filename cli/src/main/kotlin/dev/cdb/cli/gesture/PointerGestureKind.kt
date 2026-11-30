package dev.cdb.cli.gesture

import dev.cdb.cli.GestureText
import dev.cdb.cli.TapText
import dev.cdb.protocol.request.Command
import dev.cdb.protocol.request.TapTarget
import dev.cdb.protocol.request.WindowSelector

internal data class PointerGestureKind(
    val name: String,
    val help: String,
    val example: String,
    val pastTense: String,
    val command: (TapTarget, WindowSelector?) -> Command,
)

internal val TAP_KIND = PointerGestureKind("tap", TapText.HELP, TapText.EXAMPLE, "Tapped", Command::Tap)

internal val DOUBLE_TAP_KIND =
    PointerGestureKind(
        "double-tap",
        GestureText.DOUBLE_TAP_HELP,
        GestureText.DOUBLE_TAP_EXAMPLE,
        "Double-tapped",
        Command::DoubleTap,
    )

internal val RIGHT_CLICK_KIND =
    PointerGestureKind(
        "right-click",
        GestureText.RIGHT_CLICK_HELP,
        GestureText.RIGHT_CLICK_EXAMPLE,
        "Right-clicked",
        Command::RightClick,
    )

internal val HOVER_KIND =
    PointerGestureKind("hover", GestureText.HOVER_HELP, GestureText.HOVER_EXAMPLE, "Hovered over", Command::Hover)
