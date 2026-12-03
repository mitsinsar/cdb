package com.mitsinsar.cdb.cli.text

private const val COLUMN_SEPARATOR = "  "

internal fun alignedLines(rows: List<List<String>>): List<String> {
    val widths = columnWidths(rows)
    return rows.map { row -> alignedLine(row, widths) }
}

private fun columnWidths(rows: List<List<String>>): List<Int> {
    val columnCount = rows.maxOfOrNull { row -> row.size } ?: 0
    return List(columnCount) { column -> rows.maxOf { row -> row[column].length } }
}

private fun alignedLine(
    row: List<String>,
    widths: List<Int>,
): String {
    val paddedCells = row.dropLast(1).mapIndexed { column, cell -> cell.padEnd(widths[column]) }
    return (paddedCells + row.last()).joinToString(COLUMN_SEPARATOR)
}
