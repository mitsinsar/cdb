package com.mitsinsar.cdb.sample

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.text.intl.Locale
import java.time.ZoneId

private const val PRINT_ENVIRONMENT_PROPERTY = "cdb.sample.printEnvironment"
private const val ENVIRONMENT_LINE_START = "cdb-sample: environment"

@Composable
internal fun SampleEnvironment() {
    if (!System.getProperty(PRINT_ENVIRONMENT_PROPERTY).toBoolean()) return
    val locale = Locale.current.toLanguageTag()
    LaunchedEffect(Unit) { println("$ENVIRONMENT_LINE_START locale=$locale zone=${ZoneId.systemDefault().id}") }
}
