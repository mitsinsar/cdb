package com.mitsinsar.cdb.cli

import com.mitsinsar.cdb.protocol.request.Command
import com.mitsinsar.cdb.protocol.request.GestureCommand
import com.mitsinsar.cdb.protocol.request.HookCommand
import com.mitsinsar.cdb.protocol.request.TapTarget
import com.mitsinsar.cdb.protocol.request.WaitCondition
import com.mitsinsar.cdb.protocol.request.WindowCommand

internal fun Command.elementTarget(): TapTarget? =
    when (this) {
        is Command.Tap -> target
        is Command.Find -> target
        is Command.Assert -> target
        is Command.Wait -> condition.elementTarget()
        is Command.Type -> target
        is Command.Key -> target
        is Command.Paste -> target
        is GestureCommand -> gestureTarget()
        is Command.Dump, is Command.Screenshot, Command.Info -> null
        Command.ClipboardGet, is Command.ClipboardSet, is Command.Logs, Command.Quit -> null
        is Command.ProcessInfo, is WindowCommand -> null
        is HookCommand -> null
    }

private fun GestureCommand.gestureTarget(): TapTarget? =
    when (this) {
        is Command.DoubleTap -> target
        is Command.RightClick -> target
        is Command.Hover -> target
        is Command.LongPress -> target
        is Command.Scroll -> container
        is Command.ScrollTo -> target
        is Command.ScrollUntil -> target
        is Command.Drag -> null
    }

private fun WaitCondition.elementTarget(): TapTarget? =
    when (this) {
        is WaitCondition.Appears -> target
        is WaitCondition.Gone -> target
        is WaitCondition.Changes -> target
        is WaitCondition.Holds -> target
        WaitCondition.Idle -> null
    }
