package dev.cdb.cli

import dev.cdb.protocol.request.Command
import dev.cdb.protocol.request.WindowSelector

internal fun Command.windowSelector(): WindowSelector? =
    when (this) {
        is Command.Dump -> window
        is Command.Tap -> window
        is Command.Screenshot -> window
        is Command.Wait -> window
        is Command.Type -> window
        is Command.Key -> window
        Command.Info -> null
        else -> gestureWindowSelector()
    }

private fun Command.gestureWindowSelector(): WindowSelector? =
    when (this) {
        is Command.DoubleTap -> window
        is Command.RightClick -> window
        is Command.Hover -> window
        is Command.LongPress -> window
        is Command.Scroll -> window
        is Command.ScrollUntil -> window
        is Command.Drag -> window
        else -> null
    }
