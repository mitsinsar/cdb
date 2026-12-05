package com.mitsinsar.cdb.cli.quit

import com.mitsinsar.cdb.cli.CommandRunner
import com.mitsinsar.cdb.cli.kill.AppKiller
import com.mitsinsar.cdb.cli.monotonicMillis

internal fun systemQuitSetup(
    runner: CommandRunner,
    killer: AppKiller,
    isStderrTerminal: Boolean,
): QuitSetup = QuitSetup(runner, ::awaitProcessExit, ::monotonicMillis, isStderrTerminal, killStopOf(killer))
