package com.mitsinsar.cdb.integration

import org.junit.jupiter.api.condition.EnabledIfSystemProperty

// The system clipboard is the developer's own, and parallel test runs race on it, so these tests run only on request:
// ./gradlew check -PclipboardTests
@Target(AnnotationTarget.CLASS)
@Retention(AnnotationRetention.RUNTIME)
@EnabledIfSystemProperty(named = "cdb.clipboardTests", matches = "true")
annotation class TouchesClipboard
