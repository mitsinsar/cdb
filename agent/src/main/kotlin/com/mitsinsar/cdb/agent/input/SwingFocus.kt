package com.mitsinsar.cdb.agent.input

import java.awt.Component

// Skiko's classes are named rather than linked, so this check also runs in an app without Skiko.
private val composeDrawingClasses =
    setOf(
        "org.jetbrains.skiko.SkiaLayer",
        "org.jetbrains.skiko.swing.SkiaSwingLayer",
    )

// Swing reports a component as focused only while its window is the active one, and the app is usually not in
// front while cdb drives it. A clicked Swing component has taken focus when it became its window's most recent
// focus owner. Compose draws every element on one component, so this says nothing about a Compose element.
internal fun hasTakenSwingFocus(
    clicked: Component,
    mostRecentFocusOwner: Component?,
): Boolean = clicked === mostRecentFocusOwner && !isDrawnByCompose(clicked)

private fun isDrawnByCompose(component: Component): Boolean =
    generateSequence(component) { ancestor -> ancestor.parent }.any(::isComposeDrawingComponent)

private fun isComposeDrawingComponent(component: Component): Boolean =
    generateSequence<Class<*>>(component.javaClass) { type -> type.superclass }
        .any { type -> type.name in composeDrawingClasses }
