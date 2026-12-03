package com.mitsinsar.cdb.integration

import org.junit.jupiter.api.condition.EnabledIfSystemProperty

// Minimising can show the window in the Dock and focusing takes keyboard focus from the developer's own apps, so
// these tests run only on request: ./gradlew :integration-tests:test -PwindowStateTests
@Target(AnnotationTarget.CLASS)
@Retention(AnnotationRetention.RUNTIME)
@EnabledIfSystemProperty(named = "cdb.windowStateTests", matches = "true")
annotation class ChangesWindowState
