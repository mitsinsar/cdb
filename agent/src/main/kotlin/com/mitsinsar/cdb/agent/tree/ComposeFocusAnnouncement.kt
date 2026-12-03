package com.mitsinsar.cdb.agent.tree

import javax.accessibility.Accessible
import javax.accessibility.AccessibleContext

// Relies on Compose Desktop internals. When focus moves, Compose makes its content component answer with the focused
// element's accessible context for 100 ms, so that screen readers announce it: skiko's HardwareLayer up to Compose 1.5,
// Compose's AccessibleFocusHelper from 1.6. Meanwhile the window's tree is that one element. At any other time an
// element's context is only ever answered by the element itself.
private val composeElementClasses =
    setOf(
        "androidx.compose.ui.platform.ComposeAccessible",
        "androidx.compose.ui.platform.a11y.ComposeAccessible",
    )
private const val ELEMENT_CONTEXT_CLASS_SUFFIX = "\$ComposeAccessibleComponent"

internal fun isAnnouncingFocus(
    accessible: Accessible,
    context: AccessibleContext,
): Boolean = !isComposeElement(accessible.javaClass.name) && isComposeElementContext(context.javaClass.name)

internal fun isComposeElement(className: String): Boolean = className in composeElementClasses

internal fun isComposeElementContext(className: String): Boolean =
    isComposeElement(className.removeSuffix(ELEMENT_CONTEXT_CLASS_SUFFIX)) &&
        className.endsWith(ELEMENT_CONTEXT_CLASS_SUFFIX)
