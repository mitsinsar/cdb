package com.mitsinsar.cdb.cli.quit

internal data class QuitNames(
    val kill: String,
    val force: String,
)

internal val CLI_QUIT_NAMES = QuitNames(kill = "cdb kill", force = "cdb quit $QUIT_FORCE_FLAG")
