package com.mitsinsar.cdb.integration

import org.junit.jupiter.api.condition.EnabledIfSystemProperty

// A native file dialog cannot be placed off screen, and the macOS panel stays on screen until the app quits, so these
// tests run only on request: ./gradlew :integration-tests:test -PnativePanelTests --tests '*FileDialogTest*'
@Target(AnnotationTarget.CLASS)
@Retention(AnnotationRetention.RUNTIME)
@EnabledIfSystemProperty(named = "cdb.nativePanelTests", matches = "true")
annotation class ShowsNativePanel
