package dev.cdb.cli

import dev.cdb.protocol.request.Command
import dev.cdb.protocol.request.GestureCommand
import dev.cdb.protocol.request.HookCommand
import dev.cdb.protocol.request.WindowSelector

internal fun Command.windowSelector(): WindowSelector? =
    when (this) {
        is Command.Dump -> window
        is Command.Tap -> window
        is Command.Find -> window
        is Command.Assert -> window
        is Command.Screenshot -> window
        is Command.Wait -> window
        is Command.Type -> window
        is Command.Key -> window
        is Command.Paste -> window
        is GestureCommand -> window
        is Command.ChangeWindow -> window
        Command.Info, Command.ClipboardGet, is Command.ClipboardSet, is Command.Logs, Command.Quit -> null
        Command.ListWindows, is Command.ProcessInfo, is HookCommand -> null
    }
