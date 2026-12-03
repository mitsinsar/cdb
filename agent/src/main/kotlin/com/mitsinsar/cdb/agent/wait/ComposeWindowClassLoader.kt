package com.mitsinsar.cdb.agent.wait

import com.mitsinsar.cdb.agent.edt.EdtOutcome
import com.mitsinsar.cdb.agent.edt.EdtRunner
import java.awt.Component
import java.awt.Container
import java.awt.Window

private val composeComponentClasses =
    setOf(
        "androidx.compose.ui.awt.ComposeWindow",
        "androidx.compose.ui.awt.ComposeDialog",
        "androidx.compose.ui.awt.ComposePanel",
    )
private const val MAX_COMPONENTS_SEARCHED = 10_000

internal sealed interface ComposeLoaderSearch {
    data class Found(
        val loader: ClassLoader,
    ) : ComposeLoaderSearch

    data object NotSeen : ComposeLoaderSearch

    data class UiThreadTimedOut(
        val message: String,
    ) : ComposeLoaderSearch
}

internal class ComposeWindowClassLoader(
    private val edtRunner: EdtRunner,
) {
    fun find(): ComposeLoaderSearch =
        when (val outcome = edtRunner.run { composeClassLoaderOf(showingWindows()) }) {
            is EdtOutcome.Done -> searchOf(outcome.value)
            EdtOutcome.TimedOut -> ComposeLoaderSearch.UiThreadTimedOut(edtRunner.timeoutMessage)
            is EdtOutcome.Failed -> ComposeLoaderSearch.NotSeen
        }

    private fun searchOf(loader: ClassLoader?): ComposeLoaderSearch {
        if (loader == null) return ComposeLoaderSearch.NotSeen
        return ComposeLoaderSearch.Found(loader)
    }

    private fun showingWindows(): List<Window> = Window.getWindows().filter { window -> window.isShowing }
}

internal fun composeClassLoaderOf(windows: List<Component>): ClassLoader? =
    componentsUnder(windows)
        .take(MAX_COMPONENTS_SEARCHED)
        .firstNotNullOfOrNull { component -> composeClassOf(component.javaClass) }
        ?.classLoader

private fun componentsUnder(roots: List<Component>): Sequence<Component> =
    sequence {
        val pending = ArrayDeque(roots)
        while (pending.isNotEmpty()) {
            val component = pending.removeFirst()
            yield(component)
            if (component is Container) pending.addAll(component.components)
        }
    }

private fun composeClassOf(componentClass: Class<*>): Class<*>? =
    generateSequence(componentClass) { type -> type.superclass }
        .firstOrNull { type -> type.name in composeComponentClasses }
