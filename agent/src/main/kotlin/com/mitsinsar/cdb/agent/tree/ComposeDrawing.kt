package com.mitsinsar.cdb.agent.tree

import java.awt.Component

// Skiko's classes are named rather than linked, so this check also runs in an app without Skiko.
private val composeDrawingClasses =
    setOf(
        "org.jetbrains.skiko.SkiaLayer",
        "org.jetbrains.skiko.swing.SkiaSwingLayer",
    )

internal fun isDrawnByCompose(component: Component): Boolean =
    generateSequence(component) { ancestor -> ancestor.parent }.any(::isComposeDrawingComponent)

private fun isComposeDrawingComponent(component: Component): Boolean =
    generateSequence<Class<*>>(component.javaClass) { type -> type.superclass }
        .any { type -> type.name in composeDrawingClasses }
