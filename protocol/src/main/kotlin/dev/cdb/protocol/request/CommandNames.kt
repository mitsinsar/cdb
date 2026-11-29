package dev.cdb.protocol.request

const val COMMAND_INFO = "info"
const val COMMAND_DUMP = "dump"
const val COMMAND_TAP = "tap"
const val COMMAND_SCREENSHOT = "screenshot"
const val COMMAND_WAIT = "wait"

val SLICE_ONE_COMMANDS: List<String> = listOf(COMMAND_INFO, COMMAND_DUMP, COMMAND_TAP, COMMAND_SCREENSHOT)
