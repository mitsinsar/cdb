package dev.cdb.agent.wait

import dev.cdb.agent.edt.EdtOutcome
import dev.cdb.agent.edt.EdtRunner
import java.awt.Window

private val composeWindowClasses =
    setOf("androidx.compose.ui.awt.ComposeWindow", "androidx.compose.ui.awt.ComposeDialog")

internal class ComposeWindowClassLoader(
    private val edtRunner: EdtRunner,
) {
    fun find(): ClassLoader? {
        val outcome = edtRunner.run { composeClassLoaderOf(Window.getWindows().toList()) }
        return (outcome as? EdtOutcome.Done)?.value
    }
}

internal fun composeClassLoaderOf(windows: List<Any>): ClassLoader? =
    windows.firstNotNullOfOrNull { window -> composeWindowClassOf(window.javaClass) }?.classLoader

private fun composeWindowClassOf(windowClass: Class<*>): Class<*>? =
    generateSequence(windowClass) { type -> type.superclass }.firstOrNull { type -> type.name in composeWindowClasses }
