package com.mitsinsar.cdb.cli.launchrecord

import com.mitsinsar.cdb.cli.selection.DiagnoseNoApp
import com.mitsinsar.cdb.client.discovery.AppDirectory

internal data class LaunchLookup(
    val directory: AppDirectory,
    val records: LaunchRecordStore,
    val diagnoseNoApp: DiagnoseNoApp,
)
