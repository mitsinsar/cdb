package dev.cdb.cli

import dev.cdb.protocol.request.Command
import dev.cdb.protocol.request.TapTarget
import dev.cdb.protocol.request.WaitCondition

internal fun Command.elementTarget(): TapTarget? =
    when (this) {
        is Command.Tap -> target
        is Command.Find -> target
        is Command.Assert -> target
        is Command.Wait -> condition.elementTarget()
        is Command.Type -> target
        is Command.Key -> target
        is Command.DoubleTap -> target
        is Command.RightClick -> target
        is Command.Hover -> target
        is Command.LongPress -> target
        is Command.Scroll -> container
        is Command.ScrollUntil -> target
        is Command.Drag, is Command.Dump, is Command.Screenshot, Command.Info -> null
    }

private fun WaitCondition.elementTarget(): TapTarget? =
    when (this) {
        is WaitCondition.Appears -> target
        is WaitCondition.Gone -> target
        is WaitCondition.Changes -> target
        is WaitCondition.Holds -> target
        WaitCondition.Idle -> null
    }
