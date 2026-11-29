package dev.cdb.agent

import dev.cdb.protocol.request.COMMAND_DUMP
import dev.cdb.protocol.request.COMMAND_INFO
import dev.cdb.protocol.request.COMMAND_SCREENSHOT
import dev.cdb.protocol.request.COMMAND_TAP
import dev.cdb.protocol.request.COMMAND_WAIT
import dev.cdb.protocol.request.Command
import kotlin.reflect.KClass

private val wireNames: Map<KClass<out Command>, String> =
    mapOf(
        Command.Info::class to COMMAND_INFO,
        Command.Dump::class to COMMAND_DUMP,
        Command.Tap::class to COMMAND_TAP,
        Command.Screenshot::class to COMMAND_SCREENSHOT,
        Command.Wait::class to COMMAND_WAIT,
    )

internal fun wireNamesOf(commandClasses: Collection<KClass<out Command>>): List<String> =
    commandClasses.map(wireNames::getValue)
