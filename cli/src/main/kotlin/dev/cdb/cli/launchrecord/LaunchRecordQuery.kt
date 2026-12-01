package dev.cdb.cli.launchrecord

internal fun findRecord(
    records: List<LaunchRecord>,
    query: String?,
): LaunchRecord? {
    val newestFirst = records.sortedByDescending { record -> record.startedAt }
    if (query == null) return newestFirst.firstOrNull()
    return newestFirst.firstOrNull { record -> isNamedBy(record, query) }
}

private fun isNamedBy(
    record: LaunchRecord,
    query: String,
): Boolean = record.name == query || record.pid.toString() == query || record.launchId == query
