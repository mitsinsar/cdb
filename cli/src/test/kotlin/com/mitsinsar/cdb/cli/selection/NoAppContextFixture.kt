package com.mitsinsar.cdb.cli.selection

import java.nio.file.Path

internal val START_AN_APP =
    DiagnosisLine(DiagnosisKind.NOTHING_RUNNING, "Start an app with cdb launch, or add the Gradle plugin.")

internal val noDiagnosis: DiagnoseNoApp = { _ -> emptyList() }

internal fun noAppContextIn(
    cdbHome: Path,
    diagnosis: List<DiagnosisLine> = emptyList(),
): NoAppContext = NoAppContext(cdbHome) { diagnosis }
