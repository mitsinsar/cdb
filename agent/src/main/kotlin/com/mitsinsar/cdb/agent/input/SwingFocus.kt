package com.mitsinsar.cdb.agent.input

import com.mitsinsar.cdb.agent.tree.isDrawnByCompose
import java.awt.Component

// Swing reports a component as focused only while its window is the active one, and the app is usually not in
// front while cdb drives it. A clicked Swing component has taken focus when it became its window's most recent
// focus owner. Compose draws every element on one component, so this says nothing about a Compose element.
internal fun hasTakenSwingFocus(
    clicked: Component,
    mostRecentFocusOwner: Component?,
): Boolean = clicked === mostRecentFocusOwner && !isDrawnByCompose(clicked)
