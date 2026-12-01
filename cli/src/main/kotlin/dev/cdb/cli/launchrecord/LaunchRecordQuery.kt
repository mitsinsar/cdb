package dev.cdb.cli.launchrecord

internal fun newestFirst(records: List<LaunchRecord>): List<LaunchRecord> =
    records.sortedByDescending { record -> record.startedAt }

internal fun findRecord(
    records: List<LaunchRecord>,
    query: String?,
): LaunchRecord? {
    val ordered = newestFirst(records)
    if (query == null) return ordered.firstOrNull()
    return ordered.firstOrNull { record -> isNamedBy(record, query) }
}

private fun isNamedBy(
    record: LaunchRecord,
    query: String,
): Boolean = record.name == query || record.pid.toString() == query || record.launchId == query
