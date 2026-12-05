package com.mitsinsar.cdb.cli.quit

import com.mitsinsar.cdb.cli.kill.AppKiller
import com.mitsinsar.cdb.cli.kill.DEFAULT_KILL_TIMEOUT_MS
import com.mitsinsar.cdb.cli.kill.KillReport
import com.mitsinsar.cdb.cli.stop.StopMode
import com.mitsinsar.cdb.cli.stop.StopPlan
import com.mitsinsar.cdb.protocol.discovery.PortFile

private val FORCED_QUIT_PLAN = StopPlan(StopMode.GRACEFUL_THEN_FORCED, DEFAULT_KILL_TIMEOUT_MS)

internal fun killStopOf(killer: AppKiller): (PortFile) -> KillReport =
    { app -> killer.stop(listOf(app), FORCED_QUIT_PLAN) }
