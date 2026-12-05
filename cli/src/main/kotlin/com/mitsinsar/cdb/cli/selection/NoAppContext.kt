package com.mitsinsar.cdb.cli.selection

import com.mitsinsar.cdb.client.discovery.AppDirectory
import com.mitsinsar.cdb.client.discovery.RunningApps
import com.mitsinsar.cdb.client.discovery.SweptApps
import java.nio.file.Path

internal typealias DiagnoseNoApp = (SweptApps) -> List<DiagnosisLine>

internal class NoAppContext(
    val cdbHome: Path,
    val diagnose: () -> List<DiagnosisLine>,
)

internal fun noAppContextOf(
    directory: AppDirectory,
    listed: RunningApps.Listed,
    diagnoseNoApp: DiagnoseNoApp,
): NoAppContext = NoAppContext(directory.home) { diagnoseNoApp(SweptApps(listed.apps, listed.removedCount)) }
