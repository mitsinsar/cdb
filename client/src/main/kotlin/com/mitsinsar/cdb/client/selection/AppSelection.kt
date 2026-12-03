package com.mitsinsar.cdb.client.selection

import com.mitsinsar.cdb.client.InternalCdbApi
import com.mitsinsar.cdb.protocol.discovery.PortFile

@InternalCdbApi
sealed interface AppSelection {
    data class Selected(
        val app: PortFile,
    ) : AppSelection

    sealed interface NotSelected : AppSelection

    data object NoneRunning : NotSelected

    data class NoMatch(
        val query: String,
        val running: List<PortFile>,
    ) : NotSelected

    data class SeveralRunning(
        val running: List<PortFile>,
    ) : NotSelected
}

@InternalCdbApi
fun selectApp(
    running: List<PortFile>,
    query: String?,
): AppSelection {
    if (running.isEmpty()) return AppSelection.NoneRunning
    if (query == null) return selectWithoutQuery(running)
    return selectByQuery(running, query)
}

private fun selectWithoutQuery(running: List<PortFile>): AppSelection =
    if (running.size == 1) AppSelection.Selected(running.single()) else AppSelection.SeveralRunning(running)

private fun selectByQuery(
    running: List<PortFile>,
    query: String,
): AppSelection {
    val matching = running.filter { app -> app.pid.toString() == query || app.name == query }
    if (matching.isEmpty()) return AppSelection.NoMatch(query, running)
    return selectWithoutQuery(matching)
}
