package com.mitsinsar.cdb.cli

import com.mitsinsar.cdb.protocol.request.Command
import com.mitsinsar.cdb.protocol.request.FEATURE_CLEAR_FIELD
import com.mitsinsar.cdb.protocol.request.FEATURE_DRAG_VIA
import com.mitsinsar.cdb.protocol.request.FEATURE_ELEMENT_CHECKS
import com.mitsinsar.cdb.protocol.request.FEATURE_SCREENSHOT_TREE
import com.mitsinsar.cdb.protocol.request.FEATURE_SELECTOR_MARK
import com.mitsinsar.cdb.protocol.request.FEATURE_SELECTOR_REGEX
import com.mitsinsar.cdb.protocol.request.FEATURE_SELECTOR_ROLE
import com.mitsinsar.cdb.protocol.request.GestureCommand
import com.mitsinsar.cdb.protocol.request.HookCommand
import com.mitsinsar.cdb.protocol.request.TapTarget
import com.mitsinsar.cdb.protocol.request.TextMatch
import com.mitsinsar.cdb.protocol.request.WaitCondition
import com.mitsinsar.cdb.protocol.request.WindowCommand

internal fun requiredFeatures(command: Command): Set<String> {
    val features = targetsOf(command).flatMapTo(linkedSetOf(), ::featuresOf)
    if (command is Command.Wait && command.condition is WaitCondition.Holds) features.add(FEATURE_ELEMENT_CHECKS)
    if (command is Command.Screenshot && command.withTree) features.add(FEATURE_SCREENSHOT_TREE)
    if (command is Command.Type && command.text.isEmpty()) features.add(FEATURE_CLEAR_FIELD)
    if (command is Command.Drag && command.via.isNotEmpty()) features.add(FEATURE_DRAG_VIA)
    return features
}

internal fun targetsOf(command: Command): List<TapTarget> =
    when (command) {
        is Command.Tap -> listOf(command.target)
        is Command.Find -> listOf(command.target)
        is Command.Assert -> listOf(command.target)
        is Command.Wait -> listOfNotNull(awaitedTarget(command.condition))
        is Command.Type -> listOfNotNull(command.target)
        is Command.Key -> listOfNotNull(command.target)
        is Command.Paste -> listOfNotNull(command.target)
        is GestureCommand -> gestureTargets(command)
        Command.Info, is Command.Dump, is Command.Screenshot -> emptyList()
        Command.ClipboardGet, is Command.ClipboardSet, is Command.Logs, Command.Quit -> emptyList()
        is Command.ProcessInfo, is WindowCommand -> emptyList()
        is HookCommand -> emptyList()
    }

private fun gestureTargets(command: GestureCommand): List<TapTarget> =
    when (command) {
        is Command.DoubleTap -> listOf(command.target)
        is Command.RightClick -> listOf(command.target)
        is Command.Hover -> listOf(command.target)
        is Command.LongPress -> listOf(command.target)
        is Command.Scroll -> listOfNotNull(command.container)
        is Command.ScrollTo -> listOf(command.target)
        is Command.ScrollUntil -> listOfNotNull(command.target, command.container)
        is Command.Drag -> listOf(command.from, command.to)
    }

private fun awaitedTarget(condition: WaitCondition): TapTarget? =
    when (condition) {
        is WaitCondition.Appears -> condition.target
        is WaitCondition.Gone -> condition.target
        is WaitCondition.Changes -> condition.target
        is WaitCondition.Holds -> condition.target
        WaitCondition.Idle -> null
    }

private fun featuresOf(target: TapTarget): List<String> =
    when (target) {
        is TapTarget.ByText -> listOfNotNull(roleFeature(target.role), regexFeature(target.match))
        is TapTarget.ByTag -> listOfNotNull(roleFeature(target.role))
        is TapTarget.ByRole -> listOf(FEATURE_SELECTOR_ROLE)
        is TapTarget.At -> emptyList()
        is TapTarget.ByMark -> listOf(FEATURE_SELECTOR_MARK)
    }

private fun roleFeature(role: String?): String? = role?.let { FEATURE_SELECTOR_ROLE }

private fun regexFeature(match: TextMatch): String? = FEATURE_SELECTOR_REGEX.takeIf { match == TextMatch.REGEX }
