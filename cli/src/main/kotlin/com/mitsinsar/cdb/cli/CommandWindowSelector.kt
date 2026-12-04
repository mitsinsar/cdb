package com.mitsinsar.cdb.cli

import com.mitsinsar.cdb.protocol.request.Command
import com.mitsinsar.cdb.protocol.request.GestureCommand
import com.mitsinsar.cdb.protocol.request.HookCommand
import com.mitsinsar.cdb.protocol.request.WindowCommand
import com.mitsinsar.cdb.protocol.request.WindowSelector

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
        is WindowCommand -> windowCommandSelector()
        Command.Info, Command.ClipboardGet, is Command.ClipboardSet, is Command.Logs, Command.Quit -> null
        is Command.ProcessInfo, is HookCommand -> null
    }

private fun WindowCommand.windowCommandSelector(): WindowSelector? =
    when (this) {
        Command.ListWindows -> null
        is Command.ChangeWindow -> window
        is Command.DialogChoose -> window
        is Command.DialogCancel -> window
        is Command.ListMenu -> window
        is Command.InvokeMenu -> window
    }
