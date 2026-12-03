package com.mitsinsar.cdb.integration

private const val SHOW_WINDOWS_PROPERTY = "cdb.showSampleWindows"
private const val HIDDEN_FROM_DOCK = "-Dapple.awt.UIElement=true"
private const val OFF_SCREEN = "-Dcdb.sample.offscreen=true"

val hiddenSampleJvmArguments: List<String> =
    if (System.getProperty(SHOW_WINDOWS_PROPERTY).toBoolean()) {
        listOf(HIDDEN_FROM_DOCK)
    } else {
        listOf(HIDDEN_FROM_DOCK, OFF_SCREEN)
    }

val hiddenSampleJvmOptions: String = hiddenSampleJvmArguments.joinToString(" ")
