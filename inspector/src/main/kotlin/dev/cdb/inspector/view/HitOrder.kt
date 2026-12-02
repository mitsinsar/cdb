package dev.cdb.inspector.view

internal fun hitOrderOf(rows: List<NodeRow>): List<Int> =
    rows
        .filter { row -> row.isShowing && row.area != null }
        .sortedWith(compareByDescending<NodeRow> { row -> row.depth }.thenByDescending { row -> row.id })
        .map { row -> row.id }
