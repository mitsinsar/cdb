package com.mitsinsar.cdb.cli.launchrecord

import java.time.Instant
import java.time.format.DateTimeParseException

internal fun newestFirst(records: List<LaunchRecord>): List<LaunchRecord> =
    records.sortedByDescending { record -> startedInstantOf(record) }

private fun startedInstantOf(record: LaunchRecord): Instant = startedInstantOrNull(record) ?: Instant.MIN

internal fun startedInstantOrNull(record: LaunchRecord): Instant? =
    try {
        Instant.parse(record.startedAt)
    } catch (ignoredUnreadableTime: DateTimeParseException) {
        null
    }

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
