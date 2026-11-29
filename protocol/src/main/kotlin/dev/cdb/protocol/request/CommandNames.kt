package dev.cdb.protocol.request

const val COMMAND_INFO = "info"
const val COMMAND_DUMP = "dump"
const val COMMAND_TAP = "tap"
const val COMMAND_SCREENSHOT = "screenshot"
const val COMMAND_WAIT = "wait"
const val COMMAND_TYPE = "type"
const val COMMAND_KEY = "key"

val SLICE_ONE_COMMANDS: List<String> = listOf(COMMAND_INFO, COMMAND_DUMP, COMMAND_TAP, COMMAND_SCREENSHOT)

val Command.wireName: String
    get() =
        when (this) {
            Command.Info -> COMMAND_INFO
            is Command.Dump -> COMMAND_DUMP
            is Command.Tap -> COMMAND_TAP
            is Command.Screenshot -> COMMAND_SCREENSHOT
            is Command.Wait -> COMMAND_WAIT
            is Command.Type -> COMMAND_TYPE
            is Command.Key -> COMMAND_KEY
        }
