package com.mitsinsar.cdb.cli.diagnosis

import com.mitsinsar.cdb.cli.attach.jvmAttachForThisRuntime
import com.mitsinsar.cdb.cli.launchrecord.LaunchRecordStore
import com.mitsinsar.cdb.cli.selection.DiagnoseNoApp
import com.mitsinsar.cdb.cli.selection.DiagnosisLine
import com.mitsinsar.cdb.client.discovery.AppDirectory
import com.mitsinsar.cdb.client.discovery.SweptApps
import com.mitsinsar.cdb.client.discovery.isProcessAlive
import java.nio.file.Path
import java.time.ZoneId

internal const val DIAGNOSIS_LISTING_TIMEOUT_MS = 2_000L

internal fun systemDiagnoseNoApp(directory: AppDirectory): DiagnoseNoApp =
    systemNoAppDiagnosis(directory.home, System.err::println)

internal fun systemNoAppDiagnosis(
    cdbHome: Path,
    warn: (String) -> Unit,
): (SweptApps) -> List<DiagnosisLine> {
    val reader = NoAppEvidenceReader(systemNoAppSources(cdbHome, warn))
    return { swept -> diagnose(reader.read(swept)) }
}

private fun systemNoAppSources(
    cdbHome: Path,
    warn: (String) -> Unit,
): NoAppSources =
    NoAppSources(
        listLaunches = LaunchRecordStore(cdbHome, warn)::list,
        listJvms = jvmAttachForThisRuntime()::listJvms,
        isAlive = ::isProcessAlive,
        readErrorLine = ::lastErrorLineIn,
        nowMs = System::currentTimeMillis,
        zone = ZoneId.systemDefault(),
        ownPid = ProcessHandle.current().pid(),
        listingTimeoutMs = DIAGNOSIS_LISTING_TIMEOUT_MS,
    )
